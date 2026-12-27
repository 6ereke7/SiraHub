package com.sirahub.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The figures, lists and charts of the Employer and HR Manager dashboards. Every
 * number comes from the database of the user's own company (the number of
 * companies is the number of active companies on SiraHub). The charts are
 * drawn here as SVG path data, so the pages need no chart library.
 */
public final class WorkDashboard {

    /** Size of a small chart inside a summary card (SVG viewBox). */
    private static final double SPARK_W = 160;
    private static final double SPARK_H = 48;

    /** Size and inner margins of the large line chart (SVG viewBox). */
    private static final double CHART_W = 600;
    private static final double CHART_H = 210;
    private static final double LEFT = 34;
    private static final double RIGHT = 8;
    private static final double TOP = 12;
    private static final double BOTTOM = 24;

    private WorkDashboard() {
    }

    /**
     * One summary card: the number now, how many of them are from the last 7
     * days, and the small chart of the running total over the last 14 days.
     */
    public record Stat(int value, int week, String line, String area) {

        public static Stat of(int value, int[] daily) {
            int week = 0;
            for (int i = Math.max(0, daily.length - 7); i < daily.length; i++) {
                week += daily[i];
            }
            int before = value;
            for (int count : daily) {
                before -= count;
            }
            int[] totals = new int[daily.length];
            int running = Math.max(0, before);
            for (int i = 0; i < daily.length; i++) {
                running += daily[i];
                totals[i] = running;
            }
            String[] paths = spark(totals);
            return new Stat(value, week, paths[0], paths[1]);
        }
    }

    /** One application in a dashboard list. "minutes" is how long ago it arrived. */
    public record Row(int applicationId, int seekerId, String name, boolean photo, String jobTitle,
            ApplicationStatus status, long minutes) {

        public String initials() {
            return WorkDashboard.initials(name);
        }
    }

    /** One point of the line chart, with its day and value for the tooltip. */
    public record Point(double x, double y, int value, LocalDate day) {

        public String getX() {
            return number(x);
        }

        public String getY() {
            return number(y);
        }
    }

    /** A value on the vertical axis and its height in the chart. */
    public record Tick(int value, String y) {
    }

    /** A date under the chart and its place. */
    public record Label(LocalDate day, String x) {
    }

    /** The applications per day of the last "days" days. */
    public record LineChart(int days, int total, String line, String area, List<Point> points, List<Tick> ticks,
            List<Label> labels, String bottom, String right) {

        public static LineChart of(int[] daily, LocalDate lastDay) {
            int n = daily.length;
            int max = 0;
            int total = 0;
            for (int value : daily) {
                max = Math.max(max, value);
                total += value;
            }
            int step = niceStep(max);
            int top = step * 4;
            double width = CHART_W - LEFT - RIGHT;
            double height = CHART_H - TOP - BOTTOM;
            List<Point> points = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                double x = LEFT + (n == 1 ? width / 2 : width * i / (n - 1));
                double y = TOP + height - height * daily[i] / top;
                points.add(new Point(x, y, daily[i], lastDay.minusDays(n - 1L - i)));
            }
            StringBuilder line = new StringBuilder();
            for (Point point : points) {
                line.append(line.length() == 0 ? "M" : " L").append(point.getX()).append(' ').append(point.getY());
            }
            String bottom = number(TOP + height);
            String area = line + " L" + points.get(n - 1).getX() + ' ' + bottom + " L" + points.get(0).getX()
                    + ' ' + bottom + " Z";
            List<Tick> ticks = new ArrayList<>();
            for (int i = 0; i <= 4; i++) {
                ticks.add(new Tick(step * i, number(TOP + height - height * i / 4)));
            }
            List<Label> labels = new ArrayList<>();
            int[] at = n < 4 ? new int[] {0, n - 1} : new int[] {0, (n - 1) / 3, 2 * (n - 1) / 3, n - 1};
            for (int index : at) {
                if (labels.isEmpty() || !labels.get(labels.size() - 1).day().equals(points.get(index).day())) {
                    labels.add(new Label(points.get(index).day(), points.get(index).getX()));
                }
            }
            return new LineChart(n, total, line.toString(), area, points, ticks, labels, bottom,
                    number(CHART_W - RIGHT));
        }

        public String getLeft() {
            return number(LEFT);
        }
    }

    /** One part of the ring chart: its share of the circle as stroke-dasharray and -dashoffset. */
    public record Slice(String key, int count, String dash, String offset) {
    }

    /** The applications of a period by stage, as a ring. */
    public record Donut(int total, List<Slice> slices) {

        /** Circumference of the ring: radius 15.9155, so that 100 units are the whole circle. */
        public static Donut of(List<String> keys, int[] counts) {
            int total = 0;
            for (int count : counts) {
                total += count;
            }
            List<Slice> slices = new ArrayList<>();
            double used = 0;
            for (int i = 0; i < keys.size(); i++) {
                double share = total == 0 ? 0 : 100.0 * counts[i] / total;
                slices.add(new Slice(keys.get(i), counts[i], number(share) + " " + number(100 - share),
                        number(25 - used)));
                used += share;
            }
            return new Donut(total, slices);
        }
    }

    /** The Employer's dashboard. */
    public record Employer(Stat activeJobs, Stat applications, Stat shortlisted, Stat interviews, List<Row> recent,
            LineChart performance) {
    }

    /** The HR Manager's dashboard. */
    public record Hr(Stat seekers, Stat applications, Stat interviews, Stat companies, List<Row> pending,
            Donut overview, String period) {
    }

    /** Up to two capital letters of a name, for a picture without a photo. */
    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] words = name.strip().split("\\s+");
        StringBuilder letters = new StringBuilder();
        for (String word : words) {
            if (letters.length() < 2 && !word.isEmpty()) {
                letters.appendCodePoint(word.codePointAt(0));
            }
        }
        return letters.toString().toUpperCase(Locale.ROOT);
    }

    /** Line and filled area of a small chart; a flat line in the middle when nothing changed. */
    private static String[] spark(int[] values) {
        int n = values.length;
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < n; i++) {
            double x = n == 1 ? SPARK_W : SPARK_W * i / (n - 1);
            double y = max == min ? SPARK_H * 0.7 : 4 + (SPARK_H - 8) * (max - values[i]) / (double) (max - min);
            line.append(i == 0 ? "M" : " L").append(number(x)).append(' ').append(number(y));
        }
        String area = line + " L" + number(SPARK_W) + ' ' + number(SPARK_H) + " L0 " + number(SPARK_H) + " Z";
        return new String[] {line.toString(), area};
    }

    /** 1, 2, 5, 10, 25 ... so that four steps reach the largest value. */
    private static int niceStep(int max) {
        int step = Math.max(1, (int) Math.ceil(max / 4.0));
        int[] nice = {1, 2, 3, 5, 10, 15, 20, 25, 50, 75, 100, 150, 200, 250, 500, 1000};
        for (int candidate : nice) {
            if (candidate >= step) {
                return candidate;
            }
        }
        return step;
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
