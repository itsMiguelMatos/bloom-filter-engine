import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.BitSet;

/** Fixed-size probabilistic membership set. No deletion and no concurrent mutation. */
public final class BloomFilter {
    private final BitSet bits;
    private final int m, k;
    public BloomFilter(int expectedItems, double falsePositiveTarget) {
        if (expectedItems <= 0 || !(falsePositiveTarget > 0 && falsePositiveTarget < 1))
            throw new IllegalArgumentException("invalid capacity or probability");
        double requested = Math.ceil(-expectedItems*Math.log(falsePositiveTarget)/Math.pow(Math.log(2),2));
        if (requested > Integer.MAX_VALUE) throw new IllegalArgumentException("bit count too large");
        m = Math.max(1,(int)requested);
        k = Math.max(1,(int)Math.round((double)m/expectedItems*Math.log(2)));
        bits = new BitSet(m);
    }
    private int[] positions(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buf = ByteBuffer.wrap(digest);
            long a = buf.getLong(), b = buf.getLong();
            // Reduce first so addition and multiplication cannot overflow long.
            long x = Math.floorMod(a,(long)m), y = Math.floorMod(b,(long)m);
            if (y == 0) y = 1;
            int[] indices = new int[k];
            for (int i=0;i<k;i++) indices[i]=(int)((x + i*y)%m);
            return indices;
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    public void add(String key) { for (int i:positions(key)) bits.set(i); }
    public boolean mightContain(String key) {
        for (int i:positions(key)) if (!bits.get(i)) return false;
        return true;
    }
    public int bitCount() { return m; }
    public int hashCount() { return k; }
    public double fillRatio() { return (double)bits.cardinality()/m; }
    public double approximateFalsePositiveRate() { return Math.pow(fillRatio(),k); }
    public static void main(String[] args) {
        var filter = new BloomFilter(10000,0.01);
        for (int i=0;i<10000;i++) filter.add("stored-"+i);
        int hits=0;
        for (int i=0;i<10000;i++) if(filter.mightContain("missing-"+i)) hits++;
        System.out.printf("bits=%d hashes=%d fill=%.4f false positives=%d/10000 estimated=%.4f%n",
            filter.bitCount(),filter.hashCount(),filter.fillRatio(),hits,filter.approximateFalsePositiveRate());
    }
}
