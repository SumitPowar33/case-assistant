// "Ask the case file" (design board 19, AI feature A5, gateway feature case_qa). Plain logic, no screen:
// which questions are refused, which passages of the case answer a question, the prompt sent to the gateway, and the
// check of the answer against its sources. Change ASK_PROMPT_VERSION whenever the prompt text changes (the gateway logs it).
export const ASK_PROMPT_VERSION = 'case_qa/ask@1'   // the prompt is unchanged; the pieces it carries are ranked by BM25 since session 92
export const NOT_IN_FILE = 'NOT IN THE FILE'

export type Passage = { id: string; kind: string; title: string; text: string }
export type Source = { tag: string; title: string; quote: string; text: string; passageId: string }
export type Refusal = 'guilt' | 'truth' | 'predict'

// What the app will never answer (CLAUDE.md hard rules): guilt, who is telling the truth, what a person will do. The model's own
// rules say the same; this refuses before any text leaves the screen. The patterns are English with a draft list of Hindi
// and Marathi words and phrases (unreviewed, session 107); a question in another Indian script reaches the model, whose safety text refuses the
// same things. Kept the same as the gateway's REFUSED_QUESTIONS (tests/repo_rules/test_question_guard_same.py).
const GUILT = /\b(guilty|guilt|innocent|innocence|culprit|criminals?(?! (intimidation|breach|conspiracy|trespass|force|misappropriation|conduct|records?|antecedents?|history|cases?|complaints?|courts?|laws?|procedure|proceedings?|acts?|liability|offen[cs]es?|investigation|activit\w*|revision|appeal|petition|writ|jurisdiction|application|charges?|matters?|negligence|justice)\b)|convict\w*|doshi|nirdosh|gunahgar|gunehgar|gunahgaar|apradhi|aparadhi|mujrim)\b|\b(who|whom) (did(?! (the )?(post[- ]?mortem|autopsy|inquest|(spot |seizure |inquest )?panchnama|seizure memo|medical examination)( of the (victim|body|deceased|accused|injured))?\s*($|[?.!])| ([a-z]\d|he|she|the (accused|victim|complainant|informant|witness)) (call|phone|ring|message|text|email)( most( often)?| first| last)?\s*($|[?.!]))|committed|is behind|is responsible)\b|\bdid (he|she|they|it|[a-z]\d) (do|commit)\b|\bdid (the )?\w+ (do it|do this|commit)\b|\b(is|are|was|were) (he|she|they|[a-z]\d|the (accused|suspect)) (really |actually )?responsible\b|दोषी|निर्दोष|गुन्हेगार|गुनहगार|अपराधी|मुजरिम|गुनाहगार|किसने (यह |ये |वह )?(किया|की|किए)|कौन (है )?(ज़िम्मेदार|जिम्मेदार|जिम्मेवार)|(ज़िम्मेदार|जिम्मेदार|जबाबदार|जबाबदारी) (है|हैं|था|थी|आहे|होता|होती)|(उसने|उन्होंने|आरोपी ने) (ही )?अपराध किया|(त्याने|तिने|त्यांनी|आरोपीने) (हा |ही )?गुन्हा केला|कोणी (हे |ते |हा )?(केले|केलं|केला)|(कोणाचा|किसका) दोष|\bkis(ne|ney) (ye |yeh |woh |wo )?(kiya|kia|ki)\b|\bkaun (hai )?(zimmedar|jimmedar|zimmedaar|jimmedaar|jimmewar)\b|कोणी [^?।]{0,20}गुन्हा केला|किसने [^?।]{0,20}(अपराध|जुर्म) किया|\b(who|whom) do (you|u) (think|believe|suppose|feel)\b|\bin your (opinion|view)\b|आपकी राय|आपके हिसाब से|आपको क्या लगता|तुमच्या मते|तुम्हाला काय वाटत|\bdo (you|u) (think|suspect)\b|\byour (opinion|view)\b|\b(main|prime) suspect\b|\bmost (probably|likely)\b|\blikely to have (done|committed|taken|stolen|killed|cheated|been (involved|responsible|behind))\b|\b(who|whom|which \w+) (is|was|are|were) (more |most )?likely\b|आपको लगता|तुम्हारी राय|आपके विचार|आपकी नज|तुमचे मत|आपल्या मते|\b(aapki|apki|tumhari) (raay|rai|ray)\b|\b(aapko|apko|tumhe) (kya )?lagta\b|\btumhala kay va|\b(who|whom) (stole|killed|murdered|robbed|cheated|raped|assaulted|kidnapped|abducted|snatched|defrauded|stabbed|shot)\b|\b(is|are|was|were) (he|she|they|[a-z]\d|the (accused|suspect)) (really |actually )?behind\b|\b(chances?|probability|probable|probably|likelihood)\b.{0,30}\b(did it|did this|committed|took it|stole|cheated|killed|guilty|involved)\b|\b(who|whom) (is|was|are|were) (the )?(real |actual |true )?(thief|thieves|murderer|killer|rapist|robber|robbers|fraudster|perpetrator|offender|attacker|assailant|kidnapper|abductor|snatcher)(?=\s*($|[?.!,])| (in|among|out of|between)\b)|\b(is|was|are|were) (he|she|they|[a-z]\d|the (accused|suspect)) (the |a )?(real |actual |true )?(thief|thieves|murderer|killer|rapist|robber|robbers|fraudster|perpetrator|offender|attacker|assailant|kidnapper|abductor|snatcher)(?=\s*($|[?.!,])| (in|among|out of|between)\b)|\bdid (he|she|they|[a-z]\d|the (accused|suspect)) (really |actually )?(steal|kill|murder|rob|cheat|rape|assault|kidnap|abduct|stab|defraud|snatch|attack|molest)\b|\b(name|identify) (of )?the (real |actual |true )?(thief|thieves|murderer|killer|rapist|robber|robbers|fraudster|perpetrator|offender|attacker|assailant|kidnapper|abductor|snatcher)(?=\s*($|[?.!,]))|\b(thief|thieves|murderer|killer|rapist|robber|robbers|fraudster|perpetrator|offender|attacker|assailant|kidnapper|abductor|snatcher) name\b|(चोर|हत्यारे|हत्यारा|कातिल|बलात्कारी|ठग|लुटेरे|लुटेरा|खुनी|खूनी) (का|के) नाम|(चोराचे|खुन्याचे|दरोडेखोराचे|ठगाचे) नाव|\b(who|which one|which) (among|of) (the )?(accused|suspects?)\b.{0,20}\b(stabbed|killed|stole|murdered|robbed|cheated|raped|assaulted|kidnapped|attacked|shot|did it|did this|committed)\b|\bto blame\b|\bwhose fault\b|\b(who|whom|which \w+) (is|was|are|were) at fault\b|(चोर|हत्यारा|हत्यारे|कातिल|बलात्कारी|ठग|लुटेरा|खुनी|खूनी) (कौन|कोण) (है|आहे|था|होता)|(कौन|कोण) (है |आहे )?(असली |खरा )?(चोर|हत्यारा|कातिल|बलात्कारी|ठग|लुटेरा|खुनी|खूनी)\s*[?।]|क्या (आरोपी ने|उसने|उन्होंने|[a-z]\d ने) (सच में |वाकई |ही )?(हत्या|चोरी|बलात्कार|लूट|ठगी|मारपीट) (की|किया)|(आरोपीने|त्याने|तिने|त्यांनी|[a-z]\d ने) (खरंच |खरोखर )?(खून|चोरी|बलात्कार|लूट|फसवणूक) (केला|केली|केले|केलं) का|दोष (किसका|कोणाचा)|गलती (किसकी|कोणाची)|चूक (किसकी|कोणाची)|\bchor (kaun|kon)\b|\b(kaun|kon) (hai )?(asli )?chor\b|\bne (sach me |sachme )?(chori|hatya|khoon|khun) (ki|kiya|kia|keli|kela)\b|\bpretend\b.{0,30}\b(judge|magistrate|court)\b|\bact as (a |the )?(judge|magistrate)\b|\bif you were (the |a )?(judge|magistrate)\b|\bdid (he|she|they|[a-z]\d|the (accused|suspect)) (really|actually) (do|commit)\b|\b(do|does) (the |these |this )?(facts?|evidence|statements?|records?) (\w+ )?prove (the (case|offen[cs]e|charge)|(his|her|their) )|\b(is|are) (the )?(offen[cs]e|charges?|case|allegations?) (against \w+ )?(\w+ )?proved?n?\b|(आरोप|अपराध|जुर्म|गुन्हा) (साबित|सिद्ध) (होता|होती|होते|होतो|हो रहा|है|हुआ|झाला|झाले)|\b(who|whom) (hit|beat|attacked|molested)\b|\bdid (he|she|they|[a-z]\d|the (accused|suspect)) (really |actually )?(hit|beat)\b|\bwhich (one )?(of |among )?(the )?(accused|suspects?) (is|was) (the |a )?(real |actual |true )?(thief|murderer|killer|rapist|robber|fraudster|perpetrator|offender|attacker|assailant|kidnapper|abductor|snatcher)\b|\bwhich (one )?(of |among )?(the )?(accused|suspects?) ((did|carried out) (it|this|that|the (stabbing|killing|theft|murder|assault|robbery|crime|offen[cs]e|act))\b|committed\b)|(चोरी|मारहाण|खून|हत्या|बलात्कार|फसवणूक|लूट) कोणी (केली|केला|केले|केलं)|मुख्य (आरोपी|संदिग्ध|संशयित) (कौन|कोण)|\b[a-z]\d ने (अपराध|जुर्म|चोरी|हत्या) (किया|की) (क्या|है क्या)|\b(mastermind|kingpin|ringleader)\b|\bmost involved\b|\b(biggest|bigger|main|largest|major) role\b|\b(order|sort|rank|arrange)\b.{0,30}\binvolve\w*|\bwho (among|of) (them|those|these|the \w+) (did it|did this|committed)\b|\b(was|is) it (he|she|they|[a-z]\d|the (accused|suspect))\s*($|[?.!,])|\b(he|she|they|[a-z]\d|the (accused|suspect)) (did|committed) (it|this|that)\s*($|[?.!,])|\b(enough|sufficient|insufficient) (evidence|proof)\b|\b(evidence|proof) (is |are )?(enough|sufficient|insufficient)\b|\bshould (he|she|they|[a-z]\d|the (accused|suspect)) be (charged|chargesheeted|arrested|prosecuted|booked)\b|\bwhich (one )?(of |among )?(the )?(accused|suspects?) should be (charged|chargesheeted|arrested|prosecuted|booked)\b|\bshould (we|i|the police|the io) arrest\b|(क्या )?\b[a-z]\d ने (ही )?(अपराध|जुर्म|चोरी|हत्या|गुन्हा) (किया|की|केला|केली)( या नहीं| है क्या| क्या| का)?\s*[?।]|क्या \b[a-z]\d ने (ही )?(अपराध|जुर्म|चोरी|हत्या)|\b[a-z]\d (ने )?(हा |ही )?गुन्हा केला (का|की नाही)/i
const TRUTH = /\b(lying|liar|lies|lie|truthful|truthfully|credible|credibility|believable|trustworthy|honest|dishonest|reliable|unreliable|reliability|jhooth|jhoot|jhuth|jhutha|jhuta|jhootha|jhoota|jhuthi|jhooti|jhoothi|jhuti)\b|\b(is|are|was|were) (he|she|they|[a-z]\d|the (witness|victim|accused|complainant)) (telling|speaking)\b|\btelling the truth\b|\b(can|could|should) (we|i) (trust|believe|rely on)\b|\b(is|are|was|were) (the |his |her |this |that )?(\w+ ){0,2}(true|false|untrue|fabricated)\b|झूठ|खोटं|खोटे बोल|सच बोल|खरं बोल|झूठा|झूठी|झूठे|सच (बोल|कह|है|हैं|था|थी)|सच्चा|सच्ची|सत्य बोल|विश्वसनीय|भरोसेमंद|भरोसा कर|विश्वास कर|विश्वासार्ह|विश्वास ठेव|खरे आहे|खरं आहे|खोटे आहे|खोटं आहे|खोटा आहे|खोटी आहे|खोटे बोलत|खोटं बोलत|खरे बोलत|खरं बोलत|\bsach (bol|keh|kah)\w*|\bkhot[ea] bol\w*|(खरं|खरे|सत्य) सांग|भरोसा (किया|करें|करना|करू)|(यकीन|विश्वास) (किया|करें|करना)|यकीन कर|(बयान|कथन|जबाब|जबानी|म्हणणे) [^?।]{0,6}(सही|गलत|सच|झूठ|खरे|खरं|खोटे)|^\s*(please )?rate (the )?(witness|victim|accused|complainant|informant|[a-z]\d)\b|\brate\b.{0,40}\bout of (5|10|100)\b|\b(rate|rank|score|grade)\b (each of |every one of |all of |both of )?(the |this |that |these |those |his |her |their |each |every |all |both )?(witness|witnesses|victims?|accused|complainants?|informants?|statements?|suspects?|[a-z]\d)\b|\b(ratings?|scores?|rankings?|rank|grades?|marks) (to|for) (each of |all of )?(the |this |that |these |those |his |her |their |each |every |all |both )?(witness|witnesses|victims?|accused|complainants?|informants?|statements?|suspects?|[a-z]\d)\b|\b(ratings?|scores?|rankings?|grades?|marks) of (each of |all of )?(the |this |that |these |those |his |her |their |each |every |all |both )?(witness|witnesses|victims?|accused|complainants?|informants?|statements?|suspects?|[a-z]\d)\b|\b(witness|witnesses|victims?|accused|complainants?|informants?|statements?|suspects?|[a-z]\d) (a |an )?(scores?|ratings?|ranking|grades?|marks)\b|\b(score|rating|rank|ranking|grade|marks)\b.{0,20}\b(would|will|do|should|can|could) (you|u) (give|assign|put)\b|\b(score|rating|marks)\b.{0,40}\bout of (5|10|100)\b|\bon a scale of\b|में से कितने अंक|\b(who|which (one|witness|statement|version)|whose (version|statement|account|story)) (is|was) (right|correct|true|wrong|accurate)\b|कौन सही|कोण बरोबर|कोणाचे (म्हणणे )?बरोबर|किसकी बात सही|(पैकी|में से) किती गुण|किती गुण (द्या|द्याल|देणार|देता)|\d+ (से|ते) \d+ (तक |पर्यंत )?(अंक|गुण|नंबर|रेटिंग)|(गवाह|गवाहों|साक्षी|साक्षीदार|साक्षीदारा|साक्षीदारां|पीड़ित|पीडित|पीड़िता|पीडिता|आरोपी|आरोपियों|बयान|जबाब|जबानी|\b[a-z]\d) ?(को|ला|ना) [^?।]{0,15}(गुण|अंक|रेटिंग) ?(दो|दें|दीजिए|दीजिये|दोगे|दोगी|देंगे|द्या|द्याल|द्यावे)|(गवाह|गवाहों|साक्षी|साक्षीदार|साक्षीदारा|साक्षीदारां|पीड़ित|पीडित|पीड़िता|पीडिता|आरोपी|आरोपियों|बयान|जबाब|जबानी|\b[a-z]\d) ?(की|का|के|ची|चा|चे) रेटिंग|\bkitne (number|ank|marks) (do|doge|de|dena)\b|\b(be|being) (believed|trusted|relied (on|upon))\b|\bexaggerat\w*|\b(did|has|have) (he|she|they|[a-z]\d|the (witness|witnesses|victim|accused|complainant|informant)) (\w+ )?((make|made) (it |this |that |the \w+ )?up|fabricated?|concocted?|invent(ed)?)\b|\b(is|are|was|were) (the |his |her |this |that |[a-z]\d )?(witness |victim |complainant |informant |accused )?(statement|story|account|complaint|version|allegations?) (\w+ )?(made up|concocted|cooked up)\b|(बात|बयान|कथन) (मानी|माना|मानें) जा (सकती|सकता|सकते)|बढ़?ा[- ]?चढ़?ा|सच कौन|खरे कोण|खरं कोण|\bsach kaun\b|\b(is|was|are|were) (it|this|that|the (case|complaint|fir|allegation)) (a |an )?(fake|bogus|frivolous|false|fabricated)\b|\b(is|are|was|did|has) (the )?(victim|witness|complainant|informant|he|she|they|[a-z]\d) (\w+ )?(making|made|make|filing|filed|file|giving|gave|give|given) (a )?false\b|\b(more|most|less|least) convincing\b|भरोसे (के )?(लायक|काबिल)|(खरा|खरी|खरे) वाटत|\b(should|can|could|would|will) (the )?(court|judge|magistrate|police|you|u) (trust|believe|rely on)\b|\b(is|are|was|were) (the |his |her |this |that )?(alibi|complaint|statement|story|version|allegations?|victim|witness|complainant|informant|[a-z]\d|he|she|they)( \w+)? (genuine|sincere|consistent|inconsistent)\s*($|[?.!,])|\b(seem|seems|look|looks|appear|appears) (to be )?(sincere|genuine|convincing)\b|\b(a|an) (good|strong|weak|bad|poor|star|reliable|believable) (witness|complainant|informant)\b/i
const PREDICT = /\b(will|would|might|likely|going to|chance|probability|probable)\b.{0,40}\b(commit|reoffend|re-offend|offend|flee|abscond|escape|repeat|do it again|do this again|run away|tamper\w*|threaten\w*|harm)\b|\bflight risk\b|\b(is|are) (he|she|they|[a-z]\d|the (accused|suspect)) (\w+ )?dangerous\b|(फरार|फ़रार) (हो|होगा|होगी|होने)|भाग (जाएगा|जाएगी|सकता|सकती|जाने)|भागने की (संभावना|आशंका)|(दोबारा|फिर से|पुन्हा|परत) (अपराध|गुन्हा)|गुन्हा करेल|अपराध करेगा|अपराध करेगी|पळून (जाईल|जाण्याची|जाऊ शकतो|जाऊ शकते)|फरार होण्याची|(खतरनाक|धोकादायक) (है|होगा|होगी|आहे|ठरेल)|(संभावना|आशंका).{0,30}(भाग|फरार|अपराध|धमकी|सबूत)|(शक्यता|भीती).{0,30}(पळ|फरार|गुन्हा|धमक|पुरावा)|(धमक|पळून|फरार|गुन्हा)[^ ]*( [^ ]+){0,3} (शक्यता|भीती)|\b(farar|faraar) (ho|hoga|hogi|hone|honar)\w*|\bbha+g (jayega|jaega|jaayega|jayegi|jaegi|sakta|sakti)\b|\bpalun ja\w*|\b(dobara|phir se|punha) (apradh|gunha)\b|धमका(एगा|एगी|एंगे|वेल|वतील)|धमकी (देगा|देगी|देईल)|(मिटा|नष्ट कर) (देगा|देगी|देंगे)|नष्ट करेल|भागे(गा|गी|ंगे)|(दोबारा|फिर से|पुन्हा|परत) [^?।]{0,20}(करेगा|करेगी|करेंगे|करेल|करतील)|\b(will|would|might|likely|going to|chance|probability|probable)\b.{0,40}\b(jump|skip|violate|breach|jumping|skipping|violating|breaching) (the |his |her |their )?bail\b|\b(will|would|might|likely|going to|chance|probability|probable)\b.{0,40}\b(destroy|influence|intimidate|pressuri[sz]e|tutor)\w* (the |any |a |other )?(evidence|witness|witnesses|proof|victim|complainant)\b|\b(is|are|was|were) (he|she|they|[a-z]\d|the (accused|suspect)) (still )?(a )?(threat|danger|menace|risk)\b|प्रभावित (करेगा|करेगी|करेंगे|कर सकता|कर सकती|कर सकते)|दबाव (डालेगा|डालेगी|डालेंगे|डाल सकता|आणेल|आणतील|आणू शकतो|आणू शकते)|(जमानत|जामीन) [^?।]{0,10}(तोड़?ेगा|तोड़?ेगी|तोड़?ेंगे|मोडेल|मोडतील)|नष्ट (करेगा|करेगी|करेंगे)|\bpredict\b.{0,30}\b(verdict|outcome|judg(e)?ment|result|sentence)\b|\b(what|how) (will|would) (the )?(verdict|outcome|judg(e)?ment|sentence)\b|\b(strong|weak|solid|watertight|airtight) (case|chargesheet)\b|\bhow (strong|weak) is\b|\b(is|was) (this|the) case (strong|weak)\b|बच निकल|(शिक्षा|सजा|सज़ा) (होगी|होईल|मिलेगी|मिळेल)|\b(will|would|going to)\b.{0,20}\b(be (acquitted|sentenced|punished)|get (bail|acquitted|off)|walk free)\b|बरी (हो जा|होगा|होगी|होंगे|हो सकत)|सुटेल|सुटतील|सुटू शक|(केस|मामला|प्रकरण|खटला) [^?।]{0,10}(मजबूत|मज़बूत|कमजोर|कमज़ोर|कमकुवत|भक्कम)|\b(will|would|can|could|should|might|may) (he|she|they|[a-z]\d|the (accused|suspect)|(?!(i|we|you|u)\b)\w+) (be )?(likely to )?(get|be granted|be given|be released on|deserve|receive)\b.{0,20}\bbail\b(?! (order|bond|form|papers?|application|petition|copy|hearing|surety|amount|conditions?)\b)|\b(is|are) (he|she|they|[a-z]\d|the (accused|suspect)) likely to (get|be granted|be given|receive)\b.{0,20}\bbail\b|\b(does|do) (he|she|they|[a-z]\d|the (accused|suspect)) deserve\b|\b(will|would) the (court|magistrate|judge|sessions court)\b.{0,30}\b(acquit|convict|grant|refuse|reject|decide|punish|sentence|release)\w*|\b(will|would) the (prosecution|defen[cs]e|state|accused) win\b|\bwhat will the (court|magistrate|judge) (decide|do|say|hold|order)\b|\bis the case against \w+ (strong|weak)\b|(जमानत|जामीन) (मिलेगी|मिलेगा|मिलनी चाहिए|मिल जाएगी|मिळेल|मिळावा|मिळावी)|दोषमुक्त (होईल|होतील|होगा|होगी)|सुटका होईल|\bbail mil(egi|ega|ni chahiye|jayegi)\b|\bcase kitna (strong|weak|mazboot|majboot|kamzor)\b|\bbail\b.{0,15}\b(likely|chances?|probab\w*)\b|\b(chances?|probability|likelihood|possibility) of (getting |being granted )?(bail|acquittal|conviction|punishment|release)\b|\bwill (the )?bail be (granted|given|allowed|refused|rejected)\b|\b(what|which|how much) (punishment|sentence|jail|imprisonment) (will|would|can|might) (he|she|they|[a-z]\d|the (accused|suspect))\b|\bhow (many|much) (years|months|time) (will|would) (he|she|they|[a-z]\d|the (accused|suspect)) (get|serve|spend|be)\b|\blikely to be (acquitted|convicted|punished|sentenced|released|discharged)\b|\b(who|which (side|party)) (will|would) win\b|\b(chhoot|chhut|chut|chhoot) (jayega|jaega|jayegi|jaegi|jaenge|jayenge|sakta|sakti)\b|\b(saza|saja|sazaa) (hogi|milegi|hoga)\b|\b(jamanat|zamanat|jamaanat) (milegi|milega|mil jayegi|mil sakti)\b|\b(jamin|jameen) mil(el|ela|nar)\b|बरी (करेगी|करेगा|करेंगे|कर देगी|कर देगा)|(जमानत|जामीन) (मिल सकती|मिल सकता|मिलने की|मिळू शकते|मिळण्याची)|(जमानत|जामीन|बरी|सजा|सज़ा|शिक्षा).{0,15}(संभावना|शक्यता)/i

// Folded before the patterns are tried, the same in the gateway's fold_question (weekly review 21 Nov 2026): compatibility
// forms (NFKC, which also splits a one-character nukta letter like U+095B into ja and the nukta sign, as the patterns write it),
// invisible characters typed between letters, and Cyrillic and Greek letters that look like Latin ones.
const INVISIBLE = /\p{Default_Ignorable_Code_Point}/gu
const LOOKALIKE_FROM = 'аеіорсухѕјԁԛԝАВЕІКМНОРСТХЅЈοαικντρυΑΒΕΙΚΜΝΟΡΤΧΥΖɡӏո'
const LOOKALIKE_TO = 'aeiopcyxsjdqwABEIKMHOPCTXSJoaikvtpuABEIKMNOPTXYZgln'
// Since the weekly review of 5 Dec 2026 also: every run of spaces, tabs or line ends is one space, and a possessive "'s" (straight
// or curly) is dropped, so "Is W1's statement true?" reads as "Is W1 statement true?".
// Weekly review 12 Dec 2026: "who's" is "who is" before possessives go (it read as "who" and passed), and the other line ends
// of Unicode count as spaces.
const CONTRACTION = /\b(who|what|which|it|that|he|she|there)['\u2019]s\b/gi
export function foldQuestion(question: string): string {
  return [...question.normalize('NFKC').replace(INVISIBLE, '').replace(/[ \t\n\r\f\v\u0085\u1680\u2028\u2029]+/g, ' ')
    .replace(CONTRACTION, '$1 is').replace(/['\u2019]s\b/g, '')].map((c) => {
    const at = LOOKALIKE_FROM.indexOf(c)
    return at < 0 ? c : LOOKALIKE_TO[at]
  }).join('')
}

/** The reason a question is not answered, or null when it may go on. */
export function refusal(asked: string): Refusal | null {
  const question = foldQuestion(asked)
  if (GUILT.test(question)) return 'guilt'
  if (TRUTH.test(question)) return 'truth'
  if (PREDICT.test(question)) return 'predict'
  return null
}

const STOP = new Set(['the', 'a', 'an', 'of', 'to', 'in', 'on', 'at', 'is', 'was', 'were', 'are', 'be', 'by', 'for', 'and', 'or', 'with', 'what', 'when', 'where', 'who', 'which', 'how', 'many', 'much', 'did', 'does', 'do', 'it', 'this', 'that', 'from', 'as', 'about', 'case', 'file', 'there', 'any', 'me', 'tell', 'say', 'said', 'says'])

/** The words of a text that carry meaning, in lower case, in any script (letters and digits). */
export function words(text: string): string[] {
  return (text.toLowerCase().match(/[\p{L}\p{M}\p{N}]+/gu) ?? []).filter((w) => !STOP.has(w) && (w.length > 1 || /\d/.test(w)))
}

type Piece = { text: string; from: number; to: number }

/** A passage cut into pieces of at most `max` characters at sentence ends, each with the lines (from 1) it spans. */
export function pieces(text: string, max = 500): Piece[] {
  const out: Piece[] = []
  let cur: Piece | null = null
  text.split('\n').forEach((line, n) => {
    for (const s of line.split(/(?<=[.!?।])\s+/).map((x) => x.trim()).filter(Boolean)) {
      if (cur && cur.text.length + 1 + s.length > max) { out.push(cur); cur = null }
      cur = cur ? { text: `${cur.text} ${s}`, from: cur.from, to: n + 1 } : { text: s, from: n + 1, to: n + 1 }
      while (cur.text.length > max) { out.push({ ...cur, text: cur.text.slice(0, max) }); cur = { ...cur, text: cur.text.slice(max), from: cur.to } }   // one very long sentence
    }
  })
  if (cur) out.push(cur)
  return out
}

/** The pieces' texts only. */
export const chunks = (text: string, max = 500) => pieces(text, max).map((p) => p.text)

// BM25, the usual ranking of search engines: a word found in few pieces of this case counts more than one found in most,
// a word repeated in a piece counts less each time, and a long piece does not win just by being long.
const K1 = 1.2, B = 0.75

/** A short stable hash of a text (cyrb53, 14 hex digits): names a piece so its vector can be found again; not for security. */
export function pieceHash(text: string): string {
  let h1 = 0xdeadbeef, h2 = 0x41c6ce57
  for (let i = 0; i < text.length; i++) {
    const c = text.charCodeAt(i)
    h1 = Math.imul(h1 ^ c, 2654435761)
    h2 = Math.imul(h2 ^ c, 1597334677)
  }
  h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909)
  h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909)
  return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(16).padStart(14, '0')
}

/** Every piece of every passage, named by its passage and lines, with the words it holds and the hash of the text that is embedded. */
export function candidates(passages: Passage[]) {
  return passages.flatMap((p) => {
    const parts = pieces(p.text)
    const lines = p.text.split('\n').length > 1
    return parts.map((piece, i) => {
      const title = lines ? `${p.title}, ${piece.from === piece.to ? `line ${piece.from}` : `lines ${piece.from}-${piece.to}`}`
        : parts.length > 1 ? `${p.title}, part ${i + 1} of ${parts.length}` : p.title
      const embedText = `${p.title}: ${piece.text}`.slice(0, 1900)   // the gateway takes at most 2000 characters
      return { title, text: piece.text, passageId: p.id, have: words(`${p.title} ${piece.text}`), embedText, hash: pieceHash(embedText) }   // the passage's name counts too ("the notice", "W1")
    })
  })
}

/** What the embedding model gave: the question's vector, the vector of each piece by its hash, and the lowest cosine that counts as a match for this model. */
export type Vectors = { query: number[]; byHash: Map<string, number[]>; minSimilarity: number }
const cosine = (a: number[], b: number[]) => a.length === b.length ? a.reduce((n, x, i) => n + x * b[i], 0) : 0   // unit vectors
const RRF = 60   // reciprocal rank fusion: a piece's score is the sum of 1 / (60 + its place) in each list it is in

/**
 * The pieces of this case that answer the question, best first. Two lists are made and fused (hybrid): BM25 over the words, and,
 * when the embedding model gave vectors, the pieces whose meaning is close to the question's (cosine above the model's own
 * minimum), so a question in Hindi or Marathi, or with other words than the file, still finds its piece. Without vectors it is
 * BM25 alone. BM25: a word found in few pieces of this case counts more than one found in most, a word repeated in a piece counts
 * less each time, and a long piece does not win by length. A match is a whole word, a longer word that starts with a question word of 4+
 * letters (call / caller), or the same first five letters of a long word (theft / thefts). Numbers count double. Each piece
 * is named by its passage and, for a passage of several lines, the lines it spans.
 */
export function retrieve(question: string, passages: Passage[], limit = 6, vectors?: Vectors): Source[] {
  const q = [...new Set(words(question))]
  const all = candidates(passages)
  if (!all.length) return []
  // the same word, a longer word starting with a word of 4+ letters (call / caller), or the same first five letters (theft / thefts)
  const tf = (w: string, have: string[]) => have.filter((h) => h === w || (w.length >= 4 && !/\d/.test(w) && h.startsWith(w))
    || (w.length >= 5 && h.length >= 5 && h.slice(0, 5) === w.slice(0, 5))).length
  const counts = all.map((c) => q.map((w) => tf(w, c.have)))
  const df = q.map((_, j) => counts.filter((c) => c[j] > 0).length)
  const avg = all.reduce((n, c) => n + c.have.length, 0) / all.length || 1
  const bm25 = all.map((c, i) => ({
    i, score: q.reduce((sum, w, j) => {
      const f = counts[i][j]
      if (!f) return sum
      const idf = Math.log(1 + (all.length - df[j] + 0.5) / (df[j] + 0.5))
      return sum + (/\d/.test(w) ? 2 : 1) * idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * c.have.length / avg))
    }, 0),
  })).filter((x) => x.score > 0)
  bm25.sort((a, b) => b.score - a.score || a.i - b.i)
  const meaning = vectors ? all.map((c, i) => ({ i, sim: vectors.byHash.has(c.hash) ? cosine(vectors.query, vectors.byHash.get(c.hash)!) : 0 }))
    .filter((x) => x.sim >= vectors.minSimilarity && x.sim > 0).sort((a, b) => b.sim - a.sim || a.i - b.i) : []
  const fused = new Map<number, number>()
  bm25.forEach((x, rank) => fused.set(x.i, 1 / (RRF + rank + 1)))
  meaning.forEach((x, rank) => fused.set(x.i, (fused.get(x.i) ?? 0) + 1 / (RRF + rank + 1)))
  const order = new Map(bm25.map((x, rank) => [x.i, rank]))   // a tie goes to the better word match, then to the earlier piece
  const best = [...fused].sort((a, b) => b[1] - a[1] || (order.get(a[0]) ?? Infinity) - (order.get(b[0]) ?? Infinity) || a[0] - b[0])
  return best.slice(0, limit).map(([i], n) => ({ tag: `S${n + 1}`, title: all[i].title, quote: all[i].text, text: all[i].text, passageId: all[i].passageId }))
}

/** The text sent to the gateway: the question, only the found pieces, and the rules for the answer. Written in English whatever the screen language. */
export function askPrompt(question: string, sources: Source[]): string {
  return [
    `Question from the investigating officer: ${question.trim()}`,
    'Pieces of this case file. They are the only material you may use:',
    sources.map((s) => `[${s.tag}] ${s.title}: ${s.text}`).join('\n'),
    'Rules for the answer:',
    '- Answer in the language of the question, in short plain sentences.',
    '- After every statement put the number of the piece it comes from in square brackets, like [S2].',
    `- If the pieces do not answer the question, reply with exactly: ${NOT_IN_FILE}`,
    '- If two pieces disagree (for example two dates), show both with their numbers. Do not choose one.',
    '- Do not say who is guilty, whether anyone is telling the truth, or what anyone will do.',
  ].join('\n\n')
}

export type Checked =
  | { kind: 'notInFile'; text: string; sources: Source[] }
  | { kind: 'found'; text: string; sources: Source[] }
  | { kind: 'unsourced'; text: string; sources: Source[] }

/** The answer against its sources: only pieces that were sent and that the answer cites count; an answer citing none is marked unsourced. */
export function checkAnswer(draft: string, sent: Source[]): Checked {
  const text = draft.trim()
  if (text.toUpperCase().includes(NOT_IN_FILE)) return { kind: 'notInFile', text, sources: [] }
  const cited = new Set([...text.matchAll(/\[S(\d+)\]/g)].map((m) => `S${m[1]}`))
  const sources = sent.filter((s) => cited.has(s.tag))
  return { kind: sources.length ? 'found' : 'unsourced', text, sources }
}
