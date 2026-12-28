package cn.jstxjf_.rte.util;

public final class EndCarFilter {

    private EndCarFilter() {
    }

    public static int strength(String[] filters, int currentCar, int totalCars, boolean headClaimed, boolean tailClaimed) {
        final boolean skipFarTail = headClaimed && totalCars > 1 && currentCar == 0;
        final boolean skipFarHead = tailClaimed && totalCars > 1 && currentCar == totalCars - 1;
        int strength = filters.length == 0 ? 1 : 0;
        for (final String filter : filters) {
            if (filter.isEmpty()) {
                continue;
            }
            if (filter.contains("%")) {
                try {
                    final String[] filterSplit = filter.split("\\+");
                    final int multiple = Integer.parseInt(filterSplit[0].replace("%", ""));
                    final int additional = filterSplit.length == 1 ? 0 : Integer.parseInt(filterSplit[1]);
                    if ((currentCar + 1 + additional) % multiple == 0) {
                        strength = 2;
                    }
                } catch (Exception ignored) {
                }
            } else {
                try {
                    final int car = Integer.parseInt(filter);
                    final boolean forward = car == currentCar + 1 && !skipFarHead;
                    final boolean backward = car == currentCar - totalCars && !skipFarTail;
                    if (forward || backward) {
                        return 3;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return strength;
    }

    public static boolean claims(String filterList, int carNumber) {
        if (filterList == null) {
            return false;
        }
        for (final String filter : filterList.split(",")) {
            if (filter.isEmpty() || filter.contains("%")) {
                continue;
            }
            try {
                if (Integer.parseInt(filter) == carNumber) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }
}
