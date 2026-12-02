package javax.microedition.sensor;
public interface SensorConnection extends javax.microedition.io.Connection {
    Data[] getData(int bufferSize) throws java.io.IOException;
}
