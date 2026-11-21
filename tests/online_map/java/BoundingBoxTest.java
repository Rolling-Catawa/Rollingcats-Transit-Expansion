import cn.jstxjf_.rte.web.core.BoundingBox;

public class BoundingBoxTest {

    public static void main(String[] args) {
        check(BoundingBox.parse("0,0,10,10").isPresent(), "valid box");
        check(BoundingBox.parse("-5.5,-3,2.25,7").isPresent(), "decimal and negative box");
        check(BoundingBox.parse("10,0,0,10").isEmpty(), "min greater than max");
        check(BoundingBox.parse("a,b,c,d").isEmpty(), "not numbers");
        check(BoundingBox.parse("0,0,10").isEmpty(), "too few values");
        check(BoundingBox.parse("0,0,10,10,5").isEmpty(), "too many values");
        check(BoundingBox.parse("0,0,NaN,1").isEmpty(), "nan value");
        check(BoundingBox.parse("0,0,Infinity,1").isEmpty(), "infinite value");
        check(BoundingBox.parse("0,0,70000,1").isEmpty(), "span too large");
        check(BoundingBox.parse("").isEmpty(), "empty text");
        check(BoundingBox.parse(null).isEmpty(), "null text");
        final BoundingBox box = BoundingBox.parse("0,0,10,10").orElseThrow();
        check(box.intersects(10, 10, 20, 20), "touching boxes intersect");
        check(!box.intersects(11, 11, 20, 20), "separate boxes do not intersect");
        check(box.intersects(-5, 2, 3, 4), "overlapping box intersects");
        check(BoundingBox.maxSpanFor(0) == 2048 && BoundingBox.maxSpanFor(1) == 8192, "fine lod spans");
        check(BoundingBox.maxSpanFor(2) == 32768 && BoundingBox.maxSpanFor(3) == 65536, "coarse lod spans");
        check(BoundingBox.parse("0,0,4096,10").orElseThrow().fitsLod(1), "box within lod one");
        check(!BoundingBox.parse("0,0,4096,10").orElseThrow().fitsLod(0), "box too wide for lod zero");
        check(!BoundingBox.parse("0,0,10,3000").orElseThrow().fitsLod(0), "box too tall for lod zero");
        System.out.println("BoundingBoxTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
