import { useEffect, useRef } from 'react'

const OPENED = 'paper-opened'

/**
 * Only one paper stands on a page at a time, so a print never carries two (the court's report must not go out with an
 * accused's copy). A component calls the returned function just before it shows its paper; every other one closes its own.
 */
export function useOnePaper(close: () => void) {
  const me = useRef({}).current
  const shut = useRef(close)
  shut.current = close
  useEffect(() => {
    const other = (e: Event) => { if ((e as CustomEvent).detail !== me) shut.current() }
    window.addEventListener(OPENED, other)
    return () => window.removeEventListener(OPENED, other)
  }, [me])
  return () => { window.dispatchEvent(new CustomEvent(OPENED, { detail: me })) }
}
