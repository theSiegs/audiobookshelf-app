import { registerPlugin, WebPlugin } from '@capacitor/core'

class AbsMediaBrowserAccessWeb extends WebPlugin {
  constructor() {
    super()
  }

  async getApps() {
    return { apps: [] }
  }

  async setAllowed() {
    return { success: false }
  }
}

const AbsMediaBrowserAccess = registerPlugin('AbsMediaBrowserAccess', {
  web: () => new AbsMediaBrowserAccessWeb()
})

export { AbsMediaBrowserAccess }
