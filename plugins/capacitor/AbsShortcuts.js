import { registerPlugin, WebPlugin } from '@capacitor/core'

class AbsShortcutsWeb extends WebPlugin {
  constructor() {
    super()
  }

  async setContinueReading() {}
}

const AbsShortcuts = registerPlugin('AbsShortcuts', {
  web: () => new AbsShortcutsWeb()
})

export { AbsShortcuts }
