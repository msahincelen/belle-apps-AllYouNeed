package javax.microedition.media;
/** Masaüstü sınaması için sahte oynatıcı arayüzü. */
public interface Player {
    int UNREALIZED = 100, REALIZED = 200, PREFETCHED = 300, STARTED = 400, CLOSED = 0;
    void realize() throws MediaException; void prefetch() throws MediaException; void start() throws MediaException;
    void stop() throws MediaException; void deallocate(); void close(); long setMediaTime(long t) throws MediaException;
    int getState(); Control getControl(String s); void setLoopCount(int n);
}
