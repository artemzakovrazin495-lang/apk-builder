package com.neon.streets;

import android.app.Activity;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
  private GLSurfaceView gl;
  private Game game;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    game = new Game(getSharedPreferences("save", MODE_PRIVATE));
    gl = new GLSurfaceView(this);
    gl.setEGLContextClientVersion(2);
    gl.setRenderer(game);
    FrameLayout root = new FrameLayout(this);
    root.addView(gl);
    root.addView(new Hud(this, game));
    setContentView(root);
  }
  @Override protected void onPause() { super.onPause(); gl.onPause(); game.save(); }
  @Override protected void onResume() { super.onResume(); gl.onResume(); }
}
