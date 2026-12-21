/**
 * Item links: audiobookshelf://item/<libraryItemId>[?action=open|read|play][&episodeId=<id>]
 *
 * open (default) shows the item page, read opens the ebook at the saved reading position,
 * play starts playback (podcasts: the given episode). Links opened from a browser never play:
 * the Android side turns play into open for them (see ItemLink.kt).
 */
const ID_PATTERN = /^[A-Za-z0-9_.:-]{1,128}$/
const ACTIONS = ['open', 'read', 'play']

// Parsed by hand: older WebViews do not give custom-scheme URLs a hostname
const LINK_PATTERN = /^audiobookshelf:\/\/item\/([^/?#]+)\/?(?:\?([^#]*))?(?:#.*)?$/i

export function parseItemLink(url) {
  if (!url || typeof url !== 'string') return null
  const match = url.trim().match(LINK_PATTERN)
  if (!match) return null

  let libraryItemId
  try {
    libraryItemId = decodeURIComponent(match[1])
  } catch (error) {
    return null
  }
  if (!ID_PATTERN.test(libraryItemId)) return null

  const params = new URLSearchParams(match[2] || '')
  const action = params.get('action') || 'open'
  if (!ACTIONS.includes(action)) return null

  const episodeId = params.get('episodeId') || null
  if (episodeId && !ID_PATTERN.test(episodeId)) return null

  return { libraryItemId, action, episodeId }
}
