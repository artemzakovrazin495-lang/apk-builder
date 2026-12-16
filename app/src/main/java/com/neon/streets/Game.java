package com.neon.streets;

import android.content.SharedPreferences;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.*;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

// Логика игры и отрисовка: весь мир состоит из кубов
class Game implements GLSurfaceView.Renderer {
  volatile float joyX, joyY;
  volatile boolean gas, fire, enterPressed;
  private float lookDelta;
  volatile float health = 100;
  volatile int money, stars;
  private volatile int mission, kills;
  private volatile float raceTime;

  private static class Car { float x, z, a, speed, max, steer, spin; float[] color; }
  private final Car[] traffic = new Car[6];
  private float eyeX, eyeZ = -18;
  private int uFog;
  private static class Npc { float x, z, a, hp, turn; int type; boolean alive; }
  private static class Bullet { float x, z, dx, dz, life; }

  private final SharedPreferences prefs;
  private final Random rnd = new Random();
  private final Car[] cars = new Car[5];
  private final Npc[] npcs = new Npc[30];       // пул NPC
  private final Bullet[] bullets = new Bullet[20]; // пул пуль
  private Car car;
  private float px, pz = -5, pa, camYaw, cooldown, calm, crimeWait, time, light;
  private long last;
  private int prog, uMvp, uColor, uAngle, aPos, aNormal;
  private final float[] proj = new float[16], view = new float[16], vp = new float[16],
      model = new float[16], mvp = new float[16];
  private FloatBuffer cube;

  private static final float[][] TARGETS = {{108, 12}, {-108, -12}};

  Game(SharedPreferences prefs) {
    this.prefs = prefs;
    money = prefs.getInt("money", 0);
    mission = prefs.getInt("mission", 0);
    float[][] colors = {{1,.2f,.2f},{.9f,.8f,.1f},{.2f,1,.4f},{.2f,.6f,1},{.8f,.3f,1}};
    float[] max = {22, 17, 30, 15, 25};
    for (int i = 0; i < 5; i++) {
      Car c = cars[i] = new Car();
      c.x = -12 + i * 6; c.z = 8; c.color = colors[i]; c.max = max[i];
    }
    for (int i = 0; i < traffic.length; i++) { // трафик по правой полосе
      Car c = traffic[i] = new Car();
      boolean north = i % 2 == 0;
      c.x = -60 + (i / 2) * 48 + (north ? -2 : 2); c.z = i * 37 - 100;
      c.a = north ? 0 : 3.14159f; c.color = colors[(i + 2) % 5];
    }
    for (int i = 0; i < npcs.length; i++) npcs[i] = new Npc();
    for (int i = 0; i < bullets.length; i++) bullets[i] = new Bullet();
  }

  synchronized void addLook(float d) { lookDelta += d; }
  private synchronized float takeLook() { float d = lookDelta; lookDelta = 0; return d; }
  boolean inCar() { return car != null; }
  void save() { prefs.edit().putInt("money", money).putInt("mission", mission).apply(); }

  String missionText() {
    int m = mission % 3;
    if (m == 0) return "Доставь посылку на пляж (жёлтый столб)";
    if (m == 1) return "Гонка на машине до центра: " + (int) Math.max(0, 40 - raceTime) + " с";
    return "Разгони банду: " + kills + "/3 красных";
  }

  // дома стоят по сетке 24x24, в середине площадь
  private static boolean building(int x, int z) {
    return Math.abs(x) <= 120 && Math.abs(z) <= 120 && !(Math.abs(x) < 25 && Math.abs(z) < 25);
  }
  private static boolean blocked(float x, float z, float r) {
    if (Math.abs(x) > 140 || Math.abs(z) > 140) return true;
    int gx = Math.round(x / 24) * 24, gz = Math.round(z / 24) * 24;
    return building(gx, gz) && Math.abs(x - gx) < 6 + r && Math.abs(z - gz) < 6 + r;
  }
  private static float dist(float x1, float z1, float x2, float z2) {
    return (float) Math.hypot(x1 - x2, z1 - z2);
  }

  private void crime(int n) {
    if (crimeWait > 0) return;
    crimeWait = 2; calm = 0; stars = Math.min(5, stars + n);
  }

  private void update(float dt) {
    time += dt; cooldown -= dt; crimeWait -= dt;
    camYaw -= takeLook();
    float jx = joyX, jy = joyY;

    if (enterPressed) {
      enterPressed = false;
      if (car != null) {
        for (int side = 0; side < 4; side++) {
          float x = car.x + (float) Math.sin(car.a + side * 1.57f) * 3;
          float z = car.z + (float) Math.cos(car.a + side * 1.57f) * 3;
          if (!blocked(x, z, .5f)) { px = x; pz = z; car.speed = 0; car = null; break; }
        }
      } else for (Car c : cars) if (dist(px, pz, c.x, c.z) < 5) { car = c; break; }
    }

    if (car != null) {
      float target = gas ? car.max : fire ? -8 : 0;
      float step = (fire ? 35 : 14) * dt;
      car.speed += Math.max(-step, Math.min(step, target - car.speed));
      car.steer = -jx * .5f;
      car.spin += car.speed * dt * 2;
      car.a -= jx * 2 * dt * Math.max(-1, Math.min(1, car.speed / 8));
      float x = car.x + (float) Math.sin(car.a) * car.speed * dt;
      float z = car.z + (float) Math.cos(car.a) * car.speed * dt;
      if (blocked(x, z, 1.6f)) car.speed *= -.3f; else { car.x = x; car.z = z; }
      px = car.x; pz = car.z;
      camYaw += Math.atan2(Math.sin(car.a - camYaw), Math.cos(car.a - camYaw)) * Math.min(1, 3 * dt);
    } else {
      float s = (float) Math.sin(camYaw), co = (float) Math.cos(camYaw);
      float dx = s * jy - co * jx, dz = co * jy + s * jx;
      float speed = gas ? 12 : 7;
      if (dx != 0 || dz != 0) pa = (float) Math.atan2(dx, dz);
      if (!blocked(px + dx * speed * dt, pz, .5f)) px += dx * speed * dt;
      if (!blocked(px, pz + dz * speed * dt, .5f)) pz += dz * speed * dt;
      if (fire && cooldown <= 0) {
        for (Bullet b : bullets) if (b.life <= 0) {
          b.x = px; b.z = pz; b.dx = (float) Math.sin(pa); b.dz = (float) Math.cos(pa); b.life = .8f;
          cooldown = .25f;
          break;
        }
      }
    }

    for (Car t : traffic) {
      float fz = (float) Math.cos(t.a), ahead = (pz - t.z) * fz;
      t.speed = Math.abs(px - t.x) < 3 && ahead > 0 && ahead < 8 ? 0 : 9; // тормозит перед игроком
      t.z += fz * t.speed * dt; t.spin += t.speed * dt * 2;
      if (Math.abs(t.z) > 130) t.z = -Math.signum(t.z) * 130;
    }

    for (Bullet b : bullets) {
      if (b.life <= 0) continue;
      b.life -= dt; b.x += b.dx * 45 * dt; b.z += b.dz * 45 * dt;
      if (blocked(b.x, b.z, 0)) b.life = 0;
      for (Npc n : npcs) if (b.life > 0 && n.alive && dist(b.x, b.z, n.x, n.z) < 1.2f) {
        b.life = 0; n.hp -= 25;
        if (n.type != 2) crime(n.type == 1 ? 2 : 1);
        if (n.hp <= 0) { n.alive = false; if (n.type == 2 && mission % 3 == 2) kills++; }
      }
    }

    for (Npc n : npcs) {
      if (!n.alive) {
        if (rnd.nextFloat() > dt) continue;
        float a = rnd.nextFloat() * 6.28f;
        n.x = px + (float) Math.sin(a) * 40; n.z = pz + (float) Math.cos(a) * 40;
        if (blocked(n.x, n.z, 1)) continue;
        float roll = rnd.nextFloat();
        n.type = roll < .1f + stars * .1f ? 1 : roll > .8f ? 2 : 0; // пешеход, полиция, бандит
        n.alive = true; n.hp = 50; n.turn = 0;
      }
      float d = dist(px, pz, n.x, n.z);
      boolean chase = (n.type == 1 && stars > 0) || (n.type == 2 && d < 18);
      n.turn -= dt;
      if (chase && n.turn <= 0) n.a = (float) Math.atan2(px - n.x, pz - n.z);
      else if (n.turn <= 0) { n.a = rnd.nextFloat() * 6.28f; n.turn = 3; }
      float speed = chase ? 4 + stars * .5f : 2;
      float x = n.x + (float) Math.sin(n.a) * speed * dt, z = n.z + (float) Math.cos(n.a) * speed * dt;
      if (blocked(x, z, .5f)) { n.a += 1.57f; n.turn = 1; } else { n.x = x; n.z = z; }
      if (car != null && Math.abs(car.speed) > 8 && d < 2.5f) { n.alive = false; crime(1); }
      else if (chase && d < 1.8f) health -= (car == null ? 10 : 3) * dt;
      if (d > 90) n.alive = false;
    }

    // розыск спадает; розовое укрытие ускоряет это
    if (stars > 0) {
      calm += dt * (dist(px, pz, 0, -18) < 4 ? 5 : 1);
      if (calm > 20) { stars--; calm = 0; }
    }
    // зелёная аптека: лечение за 100$
    if (money >= 100 && health < 60 && dist(px, pz, 18, -18) < 4) { money -= 100; health = 100; save(); }
    if (health <= 0) { health = 100; stars = 0; car = null; px = 0; pz = -5; }

    int m = mission % 3;
    boolean done = false;
    if (m == 0) done = dist(px, pz, TARGETS[0][0], TARGETS[0][1]) < 6;
    if (m == 1) {
      raceTime = car == null ? 0 : raceTime + dt;
      if (raceTime > 40) raceTime = 0;
      done = car != null && dist(px, pz, TARGETS[1][0], TARGETS[1][1]) < 7;
    }
    if (m == 2) done = kills >= 3;
    if (done) { money += 200 + m * 300; mission++; kills = 0; raceTime = 0; save(); }
  }

  private void box(float x, float y, float z, float a, float w, float h, float d, float r, float g, float b) {
    draw(x, y, z, a, 0, w, h, d, r * light, g * light, b * light);
  }
  private boolean far(float x, float z) { return Math.abs(x - px) > 110 || Math.abs(z - pz) > 110; }

  private void drawCar(Car k) {
    if (far(k.x, k.z)) return;
    float s = (float) Math.sin(k.a), c = (float) Math.cos(k.a);
    box(k.x, .04f, k.z, k.a, 2.6f, .04f, 4.6f, .08f, .08f, .1f);               // тень
    box(k.x, .85f, k.z, k.a, 2.2f, .7f, 4.2f, k.color[0], k.color[1], k.color[2]);
    box(k.x - s * .3f, 1.5f, k.z - c * .3f, k.a, 1.9f, .65f, 2.1f, .55f, .75f, .9f); // стёкла
    box(k.x - s * .3f, 1.9f, k.z - c * .3f, k.a, 2, .18f, 1.9f, k.color[0], k.color[1], k.color[2]);
    for (int f = -1; f <= 1; f += 2)
      for (int side = -1; side <= 1; side += 2) {
        float wx = k.x + s * f * 1.35f - c * side * 1.1f, wz = k.z + c * f * 1.35f + s * side * 1.1f;
        draw(wx, .45f, wz, k.a + (f > 0 ? k.steer : 0), k.spin, .4f, .8f, .8f, .06f, .06f, .07f);
        draw(k.x + s * f * 2.12f - c * side * .7f, .9f, k.z + c * f * 2.12f + s * side * .7f, k.a, 0,
            .4f, .25f, .1f, 1, f > 0 ? .95f : .1f, f > 0 ? .7f : .1f);         // фары
      }
  }

  private void scenery(boolean night) {
    for (int r = -108; r <= 108; r += 24) {
      box(r, .005f, 0, 0, 8, .01f, 240, .16f, .16f, .19f);
      box(0, .01f, r, 0, 240, .01f, 8, .16f, .16f, .19f);
      for (int t = -117; t <= 117; t += 6) {
        if (Math.floorMod(t - 12, 24) < 6 || Math.floorMod(t - 12, 24) > 18) continue;
        if (!far(r, t)) box(r, .02f, t, 0, .25f, .01f, 2.5f, .9f, .9f, .9f);
        if (!far(t, r)) box(t, .025f, r, 0, 2.5f, .01f, .25f, .9f, .9f, .9f);
      }
      for (int q = -108; q <= 108; q += 24) // переходы
        if (!far(r, q)) for (int i = -3; i <= 3; i += 2)
          box(r + i, .03f, q + 6, 0, 1, .01f, 2.4f, .95f, .95f, .95f);
    }
    for (int x = -120; x <= 120; x += 24)
      for (int z = -120; z <= 120; z += 24) {
        if (far(x, z)) continue;
        if (building(x, z)) box(x, .06f, z, 0, 15.5f, .12f, 15.5f, .62f, .62f, .65f); // тротуар
        float tx = x + 7, tz = z + 7; // дерево
        box(tx, 1, tz, 0, .5f, 2, .5f, .45f, .28f, .15f);
        box(tx, 2.8f, tz, .6f, 2.4f, 2, 2.4f, .2f, .65f, .3f);
        box(tx, 4.1f, tz, 0, 1.4f, 1, 1.4f, .3f, .75f, .35f);
        float lx = x - 7.3f, lz = z - 7.3f; // фонарь
        box(lx, 2.2f, lz, 0, .2f, 4.4f, .2f, .2f, .2f, .25f);
        if (night) draw(lx, 4.5f, lz, 0, 0, .8f, .4f, .8f, 1, .9f, .5f);
        else box(lx, 4.5f, lz, 0, .8f, .4f, .8f, .8f, .8f, .75f);
      }
  }

  private void windows(int x, int z, float height, boolean night) {
    for (float y = 2.5f; y < height - 1; y += 3.5f) {
      if (night) draw(x, y, z, 0, 0, 12.1f, 1.2f, 12.1f, 1, .82f, .4f);
      else box(x, y, z, 0, 12.1f, 1.2f, 12.1f, .55f, .8f, 1);
    }
    box(x, height + .2f, z, 0, 12.6f, .4f, 12.6f, .25f, .22f, .28f); // крыша
  }

  private void draw(float x, float y, float z, float a, float pitch, float w, float h, float d, float r, float g, float b) {
    Matrix.setIdentityM(model, 0);
    Matrix.translateM(model, 0, x, y, z);
    Matrix.rotateM(model, 0, (float) Math.toDegrees(a), 0, 1, 0);
    Matrix.rotateM(model, 0, (float) Math.toDegrees(pitch), 1, 0, 0);
    Matrix.scaleM(model, 0, w, h, d);
    Matrix.multiplyMM(mvp, 0, vp, 0, model, 0);
    GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
    GLES20.glUniform1f(uAngle, a);
    GLES20.glUniform3f(uColor, r, g, b);
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36);
  }

  @Override public void onDrawFrame(GL10 unused) {
    long now = System.nanoTime();
    float dt = last == 0 ? 0 : Math.min(.05f, (now - last) / 1e9f);
    last = now;
    update(dt);

    light = .7f + .3f * (float) Math.sin(time * .03f + 1); // день и ночь
    boolean night = light < .58f;
    float l2 = light * light, fr = .55f * l2, fg = .75f * l2, fb = .95f * light;
    GLES20.glUniform3f(uFog, fr, fg, fb);
    GLES20.glClearColor(fr, fg, fb, 1);
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
    float s = (float) Math.sin(camYaw), c = (float) Math.cos(camYaw);
    float k1 = Math.min(1, dt * 8), back = car != null ? 15 : 12; // плавная камера
    eyeX += (px - s * back - eyeX) * k1; eyeZ += (pz - c * back - eyeZ) * k1;
    Matrix.setLookAtM(view, 0, eyeX, car != null ? 8 : 9, eyeZ, px, 1.5f, pz, 0, 1, 0);
    Matrix.multiplyMM(vp, 0, proj, 0, view, 0);

    box(0, -.5f, 0, 0, 290, 1, 290, .42f, .52f, .34f);
    scenery(night);
    for (int x = -120; x <= 120; x += 24)
      for (int z = -120; z <= 120; z += 24) {
        if (!building(x, z) || far(x, z)) continue;
        int v = Math.abs(x * 7 + z * 13) % 11;
        windows(x, z, x < -40 ? 16 + v * 2 : x > 40 ? 5 : 8, night);
        if (x < -40) box(x, 8 + v, z, 0, 12, 16 + v * 2, 12, .3f, .4f, .75f);      // центр
        else if (x > 40) box(x, 2.5f, z, 0, 12, 5, 12, .95f, .8f, .5f);             // пляж
        else box(x, 4, z, 0, 12, 8, 12, .55f, .36f, .3f);                           // промзона
      }
    box(0, .05f, -18, 0, 6, .1f, 6, 1, .2f, .8f);
    box(18, .05f, -18, 0, 6, .1f, 6, .2f, 1, .3f);
    if (mission % 3 < 2) {
      float[] t = TARGETS[mission % 3];
      box(t[0], 10, t[1], time, 2, 20, 2, 1, .9f, 0);
    }
    for (Car k : cars) drawCar(k);
    for (Car k : traffic) drawCar(k);
    for (Npc n : npcs) if (n.alive) {
      float r = n.type == 2 ? 1 : .2f, g = n.type == 0 ? .8f : .2f, b = n.type == 1 ? 1 : .2f;
      box(n.x, .9f, n.z, n.a, .9f, 1.6f, .6f, r, g, b);
      box(n.x, 2, n.z, n.a, .6f, .6f, .6f, .9f, .7f, .55f);
    }
    if (car == null) {
      box(px, .9f, pz, pa, .9f, 1.6f, .6f, 0, 1, 1);
      box(px, 2, pz, pa, .6f, .6f, .6f, .9f, .7f, .55f);
    }
    for (Bullet b : bullets) if (b.life > 0) box(b.x, 1.3f, b.z, 0, .25f, .25f, .25f, 1, 1, .2f);
  }

  @Override public void onSurfaceCreated(GL10 unused, EGLConfig config) {
    String vs = "uniform mat4 m; uniform float a; attribute vec3 p; attribute vec3 n; varying float l; varying float d;"
        + "void main(){ vec3 w = vec3(n.x*cos(a)+n.z*sin(a), n.y, n.z*cos(a)-n.x*sin(a));"
        + "l = 0.45 + 0.55*max(dot(w, normalize(vec3(0.4,0.8,0.3))), 0.0); gl_Position = m*vec4(p,1.0); d = gl_Position.w; }";
    String fs = "precision mediump float; uniform vec3 c; uniform vec3 f; varying float l; varying float d; void main(){ gl_FragColor = vec4(mix(c*l, f, clamp((d-55.0)/60.0, 0.0, 1.0)),1.0); }";
    prog = GLES20.glCreateProgram();
    GLES20.glAttachShader(prog, shader(GLES20.GL_VERTEX_SHADER, vs));
    GLES20.glAttachShader(prog, shader(GLES20.GL_FRAGMENT_SHADER, fs));
    GLES20.glLinkProgram(prog);
    GLES20.glUseProgram(prog);
    uMvp = GLES20.glGetUniformLocation(prog, "m");
    uAngle = GLES20.glGetUniformLocation(prog, "a");
    uColor = GLES20.glGetUniformLocation(prog, "c");
    uFog = GLES20.glGetUniformLocation(prog, "f");
    aPos = GLES20.glGetAttribLocation(prog, "p");
    aNormal = GLES20.glGetAttribLocation(prog, "n");

    // куб: 6 граней по 2 треугольника, позиция + нормаль
    float[] data = new float[36 * 6];
    int[][] quad = {{-1,-1},{1,-1},{1,1},{-1,-1},{1,1},{-1,1}};
    int i = 0;
    for (int axis = 0; axis < 3; axis++)
      for (int sign = -1; sign <= 1; sign += 2)
        for (int[] q : quad) {
          data[i + axis] = .5f * sign;
          data[i + (axis + 1) % 3] = .5f * q[0];
          data[i + (axis + 2) % 3] = .5f * q[1];
          data[i + 3 + axis] = sign;
          i += 6;
        }
    cube = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    cube.put(data);
    cube.position(0);
    GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, cube);
    GLES20.glEnableVertexAttribArray(aPos);
    FloatBuffer normals = cube.duplicate();
    normals.position(3);
    GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, normals);
    GLES20.glEnableVertexAttribArray(aNormal);
    GLES20.glEnable(GLES20.GL_DEPTH_TEST);
  }

  private static int shader(int type, String src) {
    int s = GLES20.glCreateShader(type);
    GLES20.glShaderSource(s, src);
    GLES20.glCompileShader(s);
    return s;
  }

  @Override public void onSurfaceChanged(GL10 unused, int w, int h) {
    GLES20.glViewport(0, 0, w, h);
    Matrix.perspectiveM(proj, 0, 60, (float) w / h, .5f, 300);
  }
}
