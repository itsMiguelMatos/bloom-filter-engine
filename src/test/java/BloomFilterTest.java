public class BloomFilterTest {
    public static void main(String[] args) {
        var f=new BloomFilter(10000,0.01);
        if(f.mightContain("not inserted")) throw new AssertionError();
        for(int i=0;i<10000;i++) f.add("stored-"+i);
        for(int i=0;i<10000;i++) if(!f.mightContain("stored-"+i)) throw new AssertionError("false negative");
        int falsePositives=0;
        for(int i=0;i<10000;i++) if(f.mightContain("missing-"+i)) falsePositives++;
        if(falsePositives>250) throw new AssertionError("unexpected rate "+falsePositives);
        try { new BloomFilter(0,0.5); throw new AssertionError(); } catch(IllegalArgumentException expected) {}
        System.out.println("BloomFilterTest OK; false positives="+falsePositives);
    }
}
