import cn.jstxjf_.rte.data.RigidCatenaryLayout;
import cn.jstxjf_.rte.data.RigidCatenaryLayout.Part;

import java.util.List;

public final class RigidCatenaryLayoutTest {

    private static int failures;

    public static void main(String[] args) {
        check("track along x", RigidCatenaryLayout.angleIndex(1, 0) == 0 && RigidCatenaryLayout.angleIndex(-1, 0) == 0);
        check("track along z", RigidCatenaryLayout.angleIndex(0, 1) == 4 && RigidCatenaryLayout.angleIndex(0, -1) == 4);
        check("diagonals", RigidCatenaryLayout.angleIndex(1, 1) == 2 && RigidCatenaryLayout.angleIndex(1, -1) == 6);
        check("22.5 degrees", RigidCatenaryLayout.angleIndex(12, 5) == 1 && RigidCatenaryLayout.angleIndex(-12, 5) == 7);

        final List<int[]> straight = RigidCatenaryLayout.supportsBetween(40, 0, 8);
        check("straight supports", straight.size() == 4 && straight.get(0)[0] == 8 && straight.get(3)[0] == 32);
        for (final int[] offset : RigidCatenaryLayout.supportsBetween(-36, 15, 10)) {
            check("supports stay on the block centres of the line", offset[0] * 15 == offset[1] * -36);
        }
        check("no centre between coprime ends", RigidCatenaryLayout.supportsBetween(13, 5, 4).isEmpty());
        check("short rails need no support", RigidCatenaryLayout.supportsBetween(6, 0, 8).isEmpty());

        final List<Part> portal = RigidCatenaryLayout.portal(10, 70, 20, 0, 3, 4);
        check("portal width", portal.size() == 8);
        check("portal posts", portal.get(0).column() && portal.get(0).z() == 17 && portal.get(7).column() && portal.get(7).z() == 24);
        check("beam ends point to their posts", portal.get(1).facing() == RigidCatenaryLayout.NORTH && portal.get(6).facing() == RigidCatenaryLayout.SOUTH);
        check("portal keeps x", portal.stream().allMatch(part -> part.x() == 10 && part.y() == 70));
        final List<Part> across = RigidCatenaryLayout.portal(10, 70, 20, 4, 3, 3);
        check("portal over a track along z", across.get(0).x() == 7 && across.get(6).x() == 13 && across.get(1).facing() == RigidCatenaryLayout.WEST);
        check("no portal on a diagonal", RigidCatenaryLayout.portal(0, 0, 0, 2, 3, 3).isEmpty());

        final List<Part> truss = RigidCatenaryLayout.truss(5, 9, 5, 1, 71);
        check("truss runs along the track", truss.size() == 9 && truss.get(8).z() == 1 && truss.get(0).facing() == RigidCatenaryLayout.NORTH);
        check("no truss on a diagonal", RigidCatenaryLayout.truss(0, 0, 4, 4, 0).isEmpty());
        if (failures > 0) {
            System.out.println("RigidCatenaryLayoutTest " + failures + " FAILED");
            System.exit(1);
        }
        System.out.println("RigidCatenaryLayoutTest OK");
    }

    private static void check(String name, boolean value) {
        if (!value) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
