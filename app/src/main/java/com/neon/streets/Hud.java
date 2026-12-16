package com.neon.streets;

import android.content.Context;
import android.graphics.*;
import android.view.*;

// Интерфейс и мультитач: слева джойстик, справа камера и кнопки
class Hud extends View {
  private final Game g;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private int stick = -1, look = -1, gasId = -1, fireId = -1;
  private float ox, oy, lx;

  Hud(Context c, Game g) { super(c); this.g = g; }

  private float bx(int i) { return getWidth() - getHeight() * (0.13f + i * 0.22f); }
  private float by() { return getHeight() * 0.83f; }

  @Override public boolean onTouchEvent(MotionEvent e) {
    int action = e.getActionMasked(), idx = e.getActionIndex(), id = e.getPointerId(idx);
    float x = e.getX(idx), y = e.getY(idx);
    if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
      int button = -1;
      for (int i = 0; i < 3; i++)
        if (Math.hypot(x - bx(i), y - by()) < getHeight() * 0.11f) button = i;
      if (button == 0) g.enterPressed = true;
      else if (button == 1) gasId = id;
      else if (button == 2) fireId = id;
      else if (x < getWidth() * 0.4f) { stick = id; ox = x; oy = y; }
      else { look = id; lx = x; }
    } else if (action == MotionEvent.ACTION_MOVE) {
      for (int i = 0; i < e.getPointerCount(); i++) {
        int pid = e.getPointerId(i);
        if (pid == stick) {
          float r = getHeight() * 0.13f;
          g.joyX = Math.max(-1, Math.min(1, (e.getX(i) - ox) / r));
          g.joyY = Math.max(-1, Math.min(1, (oy - e.getY(i)) / r));
        } else if (pid == look) {
          g.addLook((e.getX(i) - lx) / getWidth() * 4);
          lx = e.getX(i);
        }
      }
    } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
        || action == MotionEvent.ACTION_CANCEL) {
      boolean all = action == MotionEvent.ACTION_CANCEL;
      if (all || id == stick) { stick = -1; g.joyX = g.joyY = 0; }
      if (all || id == look) look = -1;
      if (all || id == gasId) gasId = -1;
      if (all || id == fireId) fireId = -1;
    }
    g.gas = gasId >= 0;
    g.fire = fireId >= 0;
    return true;
  }

  @Override protected void onDraw(Canvas c) {
    float h = getHeight();
    p.setTextSize(h * 0.045f);
    p.setColor(Color.WHITE);
    p.setShadowLayer(4, 2, 2, Color.BLACK);
    p.setTextAlign(Paint.Align.LEFT);
    String stars = "*****".substring(0, g.stars);
    c.drawText("HP " + (int) g.health + "   $" + g.money + "   Розыск: " + stars, h * 0.08f, h * 0.08f, p);
    c.drawText(g.missionText(), h * 0.08f, h * 0.15f, p);
    p.setTextAlign(Paint.Align.CENTER);
    String[] names = {"АВТО", g.inCar() ? "ГАЗ" : "БЕГ", g.inCar() ? "ТОРМОЗ" : "ОГОНЬ"};
    for (int i = 0; i < 3; i++) {
      p.setColor(0x66000000);
      c.drawCircle(bx(i), by(), h * 0.1f, p);
      p.setColor(Color.WHITE);
      c.drawText(names[i], bx(i), by() + h * 0.015f, p);
    }
    postInvalidateOnAnimation();
  }
}
