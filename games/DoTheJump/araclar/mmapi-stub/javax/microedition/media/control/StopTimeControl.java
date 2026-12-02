package javax.microedition.media.control;

import javax.microedition.media.Control;

/** Yalnızca derleme için JSR-135 taslağı (telefonda gerçeği bulunur, JAR'a girmez). */
public interface StopTimeControl extends Control {
    long RESET = Long.MAX_VALUE;

    void setStopTime(long stopTime);

    long getStopTime();
}
