package openhouse.bridge;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

final class Pipe {
    private final byte[] ring;
    private int rd, n;
    private boolean w_closed, r_closed;

    Pipe(int cap) { ring = new byte[cap]; }

    final InputStream in = new InputStream() {
        @Override public int read() throws IOException {
            byte[] b = new byte[1];
            return read(b, 0, 1) < 0 ? -1 : b[0] & 0xFF;
        }
        @Override public int read(byte[] b, int off, int len) throws IOException {
            if (len == 0) return 0;
            synchronized (Pipe.this) {
                while (n == 0) {
                    if (w_closed || r_closed) return -1;
                    try { Pipe.this.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new java.io.InterruptedIOException(); }
                }
                int got = 0;
                while (got < len && n > 0) {
                    int run = Math.min(Math.min(len - got, n), ring.length - rd);
                    System.arraycopy(ring, rd, b, off + got, run);
                    rd = (rd + run) % ring.length; n -= run; got += run;
                }
                Pipe.this.notifyAll();
                return got;
            }
        }
        @Override public int available() { synchronized (Pipe.this) { return n; } }
        @Override public void close() { synchronized (Pipe.this) { r_closed = true; Pipe.this.notifyAll(); } }
    };

    final OutputStream out = new OutputStream() {
        @Override public void write(int b) throws IOException { write(new byte[] { (byte) b }, 0, 1); }
        @Override public void write(byte[] b, int off, int len) throws IOException {
            synchronized (Pipe.this) {
                while (len > 0) {
                    if (r_closed) throw new IOException("pipe closed");
                    if (w_closed) throw new IOException("pipe closed (write end)");
                    if (n == ring.length) {
                        try { Pipe.this.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new java.io.InterruptedIOException(); }
                        continue;
                    }
                    int wr = (rd + n) % ring.length;
                    int run = Math.min(len, Math.min(ring.length - n, ring.length - wr));
                    System.arraycopy(b, off, ring, wr, run);
                    n += run; off += run; len -= run;
                    Pipe.this.notifyAll();
                }
            }
        }
        @Override public void close() { synchronized (Pipe.this) { w_closed = true; Pipe.this.notifyAll(); } }
    };
}
