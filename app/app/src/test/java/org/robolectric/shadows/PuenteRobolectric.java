package org.robolectric.shadows;

import android.graphics.Bitmap;
import android.graphics.HardwareRenderer;
import android.view.View;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.util.ReflectionHelpers;

/**
 * Robolectric deja como privadas del paquete dos cosas que las capturas necesitan: las barras del
 * sistema simuladas y la captura por hardware (la que dibuja sombras y desenfoques). Esta clase
 * vive en el mismo paquete solo para poder usarlas.
 */
public final class PuenteRobolectric {
  private PuenteRobolectric() {}

  /** Barra de estado y navegación por gestos con las medidas del S25 Ultra, en dp. */
  public static void ponerBarras(int altoEstadoDp, int altoNavegacionDp) {
    SystemUi ui = SystemUi.systemUiForDefaultDisplay();
    float densidad =
        android.content.res.Resources.getSystem().getDisplayMetrics().density;
    ui.setBehavior(
        new SystemUi.StatusBarBehavior() {
          @Override
          public SystemUi.SystemBar.Side calculateSide(int displayId) {
            return SystemUi.SystemBar.Side.TOP;
          }

          @Override
          public int calculateSize(int displayId) {
            return Math.round(altoEstadoDp * densidad);
          }
        },
        new SystemUi.NavigationBarBehavior() {
          @Override
          public SystemUi.SystemBar.Side calculateSide(int displayId) {
            return SystemUi.SystemBar.Side.BOTTOM;
          }

          @Override
          public int calculateSize(int displayId) {
            return Math.round(altoNavegacionDp * densidad);
          }
        });
  }

  /** Dibuja una ventana con el mismo motor que usa el celu y conserva la transparencia. */
  public static Bitmap dibujar(View raiz) {
    Bitmap bitmap =
        Bitmap.createBitmap(raiz.getWidth(), raiz.getHeight(), Bitmap.Config.ARGB_8888);
    // Por reflexión: ViewRootImpl y ThreadedRenderer no están en el SDK público.
    Object viewRoot = ReflectionHelpers.callInstanceMethod(raiz, "getViewRootImpl");
    Object sombra = Shadow.extract(viewRoot);
    Object renderer = ReflectionHelpers.callInstanceMethod(sombra, "getThreadedRenderer");
    if (renderer instanceof HardwareRenderer) {
      ((HardwareRenderer) renderer).setOpaque(false);
    }
    HardwareRenderingScreenshot.takeScreenshot(raiz, bitmap);
    return bitmap;
  }
}
