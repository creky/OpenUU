import { AbilityConstant, UIAbility, Want } from '@kit.AbilityKit';
import { window } from '@kit.ArkUI';

import { SessionStore } from '../service/SessionStore';

export default class EntryAbility extends UIAbility {
  private mainWin: window.Window | null = null;
  private pendingDeepLinkUri: string = '';

  onCreate(want: Want, _launchParam: AbilityConstant.LaunchParam): void {
    if (want.uri && want.uri.indexOf('openuu://') === 0) {
      this.pendingDeepLinkUri = want.uri;
    }
  }

  onNewWant(want: Want, _launchParam: AbilityConstant.LaunchParam): void {
    if (want.uri && want.uri.indexOf('openuu://') === 0) {
      SessionStore.getInstance().connectToTarget(want.uri, '');
    }
  }

  onWindowStageCreate(windowStage: window.WindowStage): void {
    const store = SessionStore.getInstance();
    store.init(this.context);

    try {
      this.mainWin = windowStage.getMainWindowSync();
      const props = this.mainWin.getWindowProperties();
      store.updateHostWindowMetrics(props.windowRect.width, props.windowRect.height);

      this.mainWin.on('windowSizeChange', (sz: window.Size) => {
        store.updateHostWindowMetrics(sz.width, sz.height);
      });
    } catch (_) {
      // Ignore on constrained window environments
    }

    windowStage.loadContent('pages/Index', (_err) => {
      if (this.pendingDeepLinkUri.length > 0) {
        const uri = this.pendingDeepLinkUri;
        this.pendingDeepLinkUri = '';
        store.connectToTarget(uri, '');
      }
    });
  }

  onWindowStageDestroy(): void {
    if (this.mainWin !== null) {
      try {
        this.mainWin.off('windowSizeChange');
      } catch (_) {
        // Ignore
      }
      this.mainWin = null;
    }
  }
}
