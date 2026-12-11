import { AbilityStage, Want } from '@kit.AbilityKit';

export default class OpenUUAbilityStage extends AbilityStage {
  onAcceptWant(want: Want): string {
    if (want.abilityName === 'RemoteWindowAbility' && want.parameters !== undefined) {
      const keyObj = want.parameters['instanceKey'];
      if (typeof keyObj === 'string' && keyObj.length > 0) {
        return `openuu_remote_${keyObj}`;
      }
      const widObj = want.parameters['windowId'];
      if (typeof widObj === 'number') {
        return `openuu_remote_win_${widObj}`;
      }
    }
    return 'openuu_main_singleton';
  }
}
