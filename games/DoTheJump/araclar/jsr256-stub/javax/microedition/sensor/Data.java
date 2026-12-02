package javax.microedition.sensor;
public interface Data {
    ChannelInfo getChannelInfo();
    double[] getDoubleValues();
    int[] getIntValues();
}
