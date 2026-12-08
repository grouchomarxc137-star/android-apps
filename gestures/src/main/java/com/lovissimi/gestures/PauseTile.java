package com.lovissimi.gestures;
import android.service.quicksettings.*;
public class PauseTile extends TileService {
 public void onStartListening(){super.onStartListening();refresh();}
 void refresh(){Tile t=getQsTile();if(t==null)return;t.setState(Prefs.enabled(this)?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);t.setSubtitle(Prefs.enabled(this)?"Tap to pause":"Paused");t.updateTile();}
 public void onClick(){super.onClick();if(isLocked()){unlockAndRun(()->toggle());}else toggle();}
 void toggle(){Prefs.get(this).edit().putBoolean("enabled",!Prefs.enabled(this)).apply();refresh();}
}
