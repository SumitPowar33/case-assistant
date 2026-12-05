package in.caseassistant;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The notice reply tracker (plan section 10, screen 4): every notice asking for documents (BNSS 94, CrPC 91 before
 * 1 July 2024, and follow-ups) of the user's case teams that is past its reply date with no complete reply, the oldest
 * first; the screen groups them by the bank or telecom company written as the addressee. Only counts of items are sent,
 * never the items themselves (they often hold account or phone numbers). "Draft a follow-up" writes a draft follow-up
 * notice from the notice's own record, by the app and not the AI; the officer reads, signs and sends it on the Notices part.
 */
@RestController
class NoticeTrackerController {
    static final String[] KINDS = {"BNSS_94", "CrPC_91", "follow_up"};
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.ENGLISH);

    private final JdbcClient db;
    private final CaseTeam team;

    NoticeTrackerController(JdbcClient db, CaseTeam team) {
        this.db = db;
        this.team = team;
    }

    /** The items of a notice not yet ticked present in any of its replies (the Notices part's rule). */
    private static final String MISSING = """
            array(select i from unnest(n.items_requested) i where not exists (
              select 1 from notice_reply r, jsonb_array_elements(r.checks) x
              where r.notice_id = n.id and x->>'item' = i and (x->>'present')::boolean))""";

    /** A later follow-up to the same addressee in the same case (a draft, or sent on or after this notice). */
    private static final String LATER = """
            from notice l where l.fir_id = n.fir_id and l.id <> n.id and l.kind = 'follow_up' and l.status <> 'cancelled'
              and lower(btrim(regexp_replace(l.addressee, '\\s+', ' ', 'g'))) = lower(btrim(regexp_replace(n.addressee, '\\s+', ' ', 'g')))
              and (l.issued_at is null or l.issued_at >= n.issued_at)""";

    @GetMapping("/api/notice-replies")
    List<Map<String, Object>> late(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        String mine = "select fir.id from fir where " + team.readableFirsSql() + " and " + team.includesSql("fir.id");
        UUID[] ids = db.sql(mine).params(me, me, me).query(UUID.class).list().toArray(UUID[]::new);
        return db.sql("""
                select n.id as notice_id, f.id as fir_id, f.fir_no, f.fir_year, s.name as station, n.kind, n.addressee, n.status,
                  n.issued_at, n.reply_due_on, ist_date(now()) - n.reply_due_on as days_late,
                  (select count(*) from notice_reply r where r.notice_id = n.id) as replies,
                  (select max(r.received_at) from notice_reply r where r.notice_id = n.id) as last_reply_at,
                  cardinality(n.items_requested) as items_asked, cardinality(%s) as items_missing,
                  (select l.id %s order by l.issued_at nulls first limit 1) as follow_up_id,
                  (select l.status %s order by l.issued_at nulls first limit 1) as follow_up_status,
                  (select l.issued_at %s order by l.issued_at nulls first limit 1) as follow_up_sent_at
                from notice n join fir f on f.id = n.fir_id join police_station s on s.id = f.station_id
                where n.fir_id = any(?) and not f.concluded and n.kind = any(?) and n.status in ('sent', 'reply_incomplete')
                  and n.reply_due_on < ist_date(now())
                order by n.reply_due_on, n.issued_at, n.id limit 500""".formatted(MISSING, LATER, LATER, LATER))
                .params(ids, KINDS).query().listOfRows();
    }

    /**
     * Writes a draft follow-up to a late notice: same addressee, the items still missing (all items when no reply came),
     * and a short letter built from the record. Refused when the notice is not late, or a follow-up is already waiting or sent.
     */
    @PostMapping("/api/notice-replies/{noticeId}/follow-up")
    @Transactional
    ResponseEntity<Map<String, UUID>> followUp(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID noticeId) throws java.sql.SQLException {
        // Two clicks at once (on this notice, or on another late one to the same addressee in the case) must draft one follow-up:
        // the case's FIR row is locked first, in its own statement, so the check below sees a follow-up committed meanwhile
        // (weekly review 5 Dec 2026). NO KEY UPDATE does not stop rows that only refer to the FIR.
        db.sql("select 1 from fir where id = (select fir_id from notice where id = ?) for no key update").param(noticeId).query().listOfRows();
        var n = db.sql("""
                select n.fir_id, n.kind, n.addressee, n.status, n.issued_at, n.reply_due_on, f.fir_no, f.fir_year, s.name as station,
                  (select count(*) from notice_reply r where r.notice_id = n.id) as replies,
                  %s as missing, n.reply_due_on < ist_date(now()) as late, exists (select 1 %s) as chased
                from notice n join fir f on f.id = n.fir_id join police_station s on s.id = f.station_id
                where n.id = ? for update of n""".formatted(MISSING, LATER)).param(noticeId).query().listOfRows();
        if (n.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the case team can do this.");   // as for a case one is not on
        var row = n.get(0);
        UUID firId = (UUID) row.get("fir_id");
        team.requireTeam(CaseTeam.user(jwt), firId);
        if (!List.of(KINDS).contains((String) row.get("kind")) || !List.of("sent", "reply_incomplete").contains((String) row.get("status"))
                || !Boolean.TRUE.equals(row.get("late")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a notice past its reply date, still waiting for a reply, gets a follow-up here.");
        if (Boolean.TRUE.equals(row.get("chased")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A follow-up to this addressee is already drafted or sent; open the Notices part.");
        String[] missing = (String[]) ((java.sql.Array) row.get("missing")).getArray();
        UUID id = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status)
                values (?, 'follow_up', ?, ?, ?, 'draft') returning id""")
                .params(firId, row.get("addressee"), missing, letter(row, missing)).query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id, "fir_id", firId));
    }

    /** The follow-up's text, in English like every notice body; the officer may change it before sending. */
    static String letter(Map<String, Object> n, String[] missing) {
        String kind = switch ((String) n.get("kind")) {
            case "BNSS_94" -> "notice under section 94 of the Bharatiya Nagarik Suraksha Sanhita, 2023";
            case "CrPC_91" -> "notice under section 91 of the Code of Criminal Procedure, 1973";
            default -> "reminder";
        };
        var issued = ((java.sql.Timestamp) n.get("issued_at")).toInstant().atZone(java.time.ZoneId.of("Asia/Kolkata")).toLocalDate();
        var due = ((java.sql.Date) n.get("reply_due_on")).toLocalDate();
        var out = new StringBuilder("To: ").append(n.get("addressee")).append("\n\nSubject: Reminder, FIR No. ")
                .append(n.get("fir_no")).append('/').append(n.get("fir_year")).append(", ").append(n.get("station")).append("\n\n")
                .append("This office's ").append(kind).append(" dated ").append(DAY.format(issued))
                .append(" asked for a reply by ").append(DAY.format(due)).append(". ")
                .append(((Number) n.get("replies")).longValue() == 0 ? "No reply has been received so far."
                        : "The reply received so far does not include everything asked for.");
        if (missing.length > 0) {
            out.append(" The following are still awaited:\n");
            for (int i = 0; i < missing.length; i++) out.append(i + 1).append(". ").append(missing[i]).append('\n');
            out.append("\nPlease send them without further delay.");
        } else {
            out.append("\n\nPlease send the reply without further delay.");
        }
        return out.toString();
    }
}
