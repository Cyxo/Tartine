package android.graphics.drawable;

import android.graphics.Path;

/**
 * Parses the SVG path commands used by vector drawables into the framework
 * {@link Path} model. Commands may be separated by whitespace, commas, or
 * nothing at all; a command letter stays in effect for subsequent coordinate
 * sets, and a moveto's later pairs are implicit lineto commands.
 */
final class VectorPathParser {

    private VectorPathParser() {
    }

    static Path parse(String data) {
        if (data == null) {
            throw new IllegalArgumentException("pathData must not be null");
        }
        Cursor input = new Cursor(data);
        Path path = new Path();
        float currentX = 0.0f;
        float currentY = 0.0f;
        float startX = 0.0f;
        float startY = 0.0f;
        float controlX = 0.0f;
        float controlY = 0.0f;
        char command = 0;
        char previousCommand = 0;

        while (true) {
            input.skipSeparators();
            if (!input.hasMore()) {
                return path;
            }
            if (isCommand(input.peek())) {
                command = input.read();
                if (command == 'Z' || command == 'z') {
                    path.close();
                    currentX = startX;
                    currentY = startY;
                    previousCommand = command;
                    command = 0;
                    continue;
                }
            }
            if (command == 0) {
                throw input.error("expected a path command");
            }
            boolean relative = Character.isLowerCase(command);
            switch (command) {
                case 'M':
                case 'm': {
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x += currentX;
                        y += currentY;
                    }
                    path.moveTo(x, y);
                    currentX = x;
                    currentY = y;
                    startX = x;
                    startY = y;
                    command = relative ? 'l' : 'L';
                    break;
                }
                case 'L':
                case 'l': {
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x += currentX;
                        y += currentY;
                    }
                    path.lineTo(x, y);
                    currentX = x;
                    currentY = y;
                    break;
                }
                case 'H':
                case 'h': {
                    float x = input.nextFloat();
                    if (relative) {
                        x += currentX;
                    }
                    path.lineTo(x, currentY);
                    currentX = x;
                    break;
                }
                case 'V':
                case 'v': {
                    float y = input.nextFloat();
                    if (relative) {
                        y += currentY;
                    }
                    path.lineTo(currentX, y);
                    currentY = y;
                    break;
                }
                case 'C':
                case 'c': {
                    float x1 = input.nextFloat();
                    float y1 = input.nextFloat();
                    float x2 = input.nextFloat();
                    float y2 = input.nextFloat();
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x1 += currentX;
                        y1 += currentY;
                        x2 += currentX;
                        y2 += currentY;
                        x += currentX;
                        y += currentY;
                    }
                    path.cubicTo(x1, y1, x2, y2, x, y);
                    controlX = x2;
                    controlY = y2;
                    currentX = x;
                    currentY = y;
                    break;
                }
                case 'S':
                case 's': {
                    float x1 = currentX;
                    float y1 = currentY;
                    if (previousCommand == 'C' || previousCommand == 'c'
                            || previousCommand == 'S' || previousCommand == 's') {
                        x1 = 2.0f * currentX - controlX;
                        y1 = 2.0f * currentY - controlY;
                    }
                    float x2 = input.nextFloat();
                    float y2 = input.nextFloat();
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x2 += currentX;
                        y2 += currentY;
                        x += currentX;
                        y += currentY;
                    }
                    path.cubicTo(x1, y1, x2, y2, x, y);
                    controlX = x2;
                    controlY = y2;
                    currentX = x;
                    currentY = y;
                    break;
                }
                case 'Q':
                case 'q': {
                    float x1 = input.nextFloat();
                    float y1 = input.nextFloat();
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x1 += currentX;
                        y1 += currentY;
                        x += currentX;
                        y += currentY;
                    }
                    path.quadTo(x1, y1, x, y);
                    controlX = x1;
                    controlY = y1;
                    currentX = x;
                    currentY = y;
                    break;
                }
                case 'T':
                case 't': {
                    float x1 = currentX;
                    float y1 = currentY;
                    if (previousCommand == 'Q' || previousCommand == 'q'
                            || previousCommand == 'T' || previousCommand == 't') {
                        x1 = 2.0f * currentX - controlX;
                        y1 = 2.0f * currentY - controlY;
                    }
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x += currentX;
                        y += currentY;
                    }
                    path.quadTo(x1, y1, x, y);
                    controlX = x1;
                    controlY = y1;
                    currentX = x;
                    currentY = y;
                    break;
                }
                case 'A':
                case 'a': {
                    float rx = input.nextFloat();
                    float ry = input.nextFloat();
                    float rotation = input.nextFloat();
                    boolean largeArc = input.nextFlag();
                    boolean sweep = input.nextFlag();
                    float x = input.nextFloat();
                    float y = input.nextFloat();
                    if (relative) {
                        x += currentX;
                        y += currentY;
                    }
                    appendArc(path, currentX, currentY, rx, ry, rotation,
                            largeArc, sweep, x, y);
                    currentX = x;
                    currentY = y;
                    controlX = x;
                    controlY = y;
                    break;
                }
                default:
                    throw input.error("unsupported path command " + command);
            }
            previousCommand = command;
        }
    }

    /**
     * Appends an SVG elliptical arc ({@code A}/{@code a}, endpoint form) as a
     * short chain of cubic Béziers. The endpoint parameters are converted to
     * center parameterization (SVG implementation notes appendix), each
     * one-quadrant-or-smaller sweep is approximated with the standard
     * {@code 4/3 tan(delta/4)} control-point factor, and the whole arc is
     * rotated by {@code rotationDegrees} around its center.
     */
    private static void appendArc(Path path, float x1, float y1, float rx,
            float ry, float rotationDegrees, boolean largeArc, boolean sweep,
            float x2, float y2) {
        if (rx == 0.0f || ry == 0.0f) {
            path.lineTo(x2, y2);
            return;
        }
        if (x1 == x2 && y1 == y2) {
            return;
        }
        double radiusX = Math.abs(rx);
        double radiusY = Math.abs(ry);
        double phi = Math.toRadians(rotationDegrees);
        double cosPhi = Math.cos(phi);
        double sinPhi = Math.sin(phi);
        double halfDx = (x1 - x2) / 2.0;
        double halfDy = (y1 - y2) / 2.0;
        double x1p = cosPhi * halfDx + sinPhi * halfDy;
        double y1p = -sinPhi * halfDx + cosPhi * halfDy;
        double rx2 = radiusX * radiusX;
        double ry2 = radiusY * radiusY;
        double x1p2 = x1p * x1p;
        double y1p2 = y1p * y1p;
        double lambda = x1p2 / rx2 + y1p2 / ry2;
        if (lambda > 1.0) {
            double grow = Math.sqrt(lambda);
            radiusX *= grow;
            radiusY *= grow;
            rx2 = radiusX * radiusX;
            ry2 = radiusY * radiusY;
        }
        double numerator = rx2 * ry2 - rx2 * y1p2 - ry2 * x1p2;
        double denominator = rx2 * y1p2 + ry2 * x1p2;
        double coef = denominator == 0.0 ? 0.0
                : Math.sqrt(Math.max(0.0, numerator / denominator));
        if (largeArc == sweep) {
            coef = -coef;
        }
        double centerXp = coef * radiusX * y1p / radiusY;
        double centerYp = -coef * radiusY * x1p / radiusX;
        double centerX = cosPhi * centerXp - sinPhi * centerYp
                + (x1 + x2) / 2.0;
        double centerY = sinPhi * centerXp + cosPhi * centerYp
                + (y1 + y2) / 2.0;
        double startVectorX = (x1p - centerXp) / radiusX;
        double startVectorY = (y1p - centerYp) / radiusY;
        double endVectorX = (-x1p - centerXp) / radiusX;
        double endVectorY = (-y1p - centerYp) / radiusY;
        double startAngle = Math.atan2(startVectorY, startVectorX);
        double delta = angleBetween(startVectorX, startVectorY,
                endVectorX, endVectorY);
        if (!sweep && delta > 0.0) {
            delta -= 2.0 * Math.PI;
        } else if (sweep && delta < 0.0) {
            delta += 2.0 * Math.PI;
        }
        int segments = Math.max(1,
                (int) Math.ceil(Math.abs(delta) / (Math.PI / 2.0)));
        double step = delta / segments;
        double factor = (4.0 / 3.0) * Math.tan(step / 4.0);
        double angle = startAngle;
        for (int i = 0; i < segments; i++) {
            double cos1 = Math.cos(angle);
            double sin1 = Math.sin(angle);
            double next = angle + step;
            double cos2 = Math.cos(next);
            double sin2 = Math.sin(next);
            double startX = centerX + radiusX * cos1 * cosPhi
                    - radiusY * sin1 * sinPhi;
            double startY = centerY + radiusX * cos1 * sinPhi
                    + radiusY * sin1 * cosPhi;
            double stopX = centerX + radiusX * cos2 * cosPhi
                    - radiusY * sin2 * sinPhi;
            double stopY = centerY + radiusX * cos2 * sinPhi
                    + radiusY * sin2 * cosPhi;
            double tangent1X = -radiusX * sin1 * cosPhi
                    - radiusY * cos1 * sinPhi;
            double tangent1Y = -radiusX * sin1 * sinPhi
                    + radiusY * cos1 * cosPhi;
            double tangent2X = -radiusX * sin2 * cosPhi
                    - radiusY * cos2 * sinPhi;
            double tangent2Y = -radiusX * sin2 * sinPhi
                    + radiusY * cos2 * cosPhi;
            path.cubicTo((float) (startX + factor * tangent1X),
                    (float) (startY + factor * tangent1Y),
                    (float) (stopX - factor * tangent2X),
                    (float) (stopY - factor * tangent2Y),
                    (float) stopX, (float) stopY);
            angle = next;
        }
    }

    private static double angleBetween(double ux, double uy, double vx,
            double vy) {
        return Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
    }

    private static boolean isCommand(char value) {
        return "MmZzLlHhVvCcSsQqTtAa".indexOf(value) >= 0;
    }

    /** Character cursor that recognizes SVG's compact number syntax. */
    private static final class Cursor {
        private final String data;
        private int at;

        private Cursor(String data) {
            this.data = data;
        }

        private boolean hasMore() {
            return at < data.length();
        }

        private char peek() {
            return data.charAt(at);
        }

        private char read() {
            return data.charAt(at++);
        }

        private void skipSeparators() {
            while (hasMore()) {
                char value = peek();
                if (!Character.isWhitespace(value) && value != ',') {
                    return;
                }
                at++;
            }
        }

        /**
         * SVG arc flag: a single {@code 0}/{@code 1}. Writers may pack two
         * flags with no separator ({@code 01}) or use a sign, so a leading
         * single digit is consumed directly and anything else falls back to
         * the numeric reader.
         */
        private boolean nextFlag() {
            skipSeparators();
            if (!hasMore()) {
                throw error("expected an arc flag");
            }
            char value = peek();
            if (value == '0' || value == '1') {
                at++;
                return value == '1';
            }
            return nextFloat() != 0.0f;
        }

        private float nextFloat() {
            skipSeparators();
            int start = at;
            if (hasMore() && (peek() == '+' || peek() == '-')) {
                at++;
            }
            while (hasMore() && Character.isDigit(peek())) {
                at++;
            }
            if (hasMore() && peek() == '.') {
                at++;
                while (hasMore() && Character.isDigit(peek())) {
                    at++;
                }
            }
            if (hasMore() && (peek() == 'e' || peek() == 'E')) {
                int exponent = at++;
                if (hasMore() && (peek() == '+' || peek() == '-')) {
                    at++;
                }
                int digits = at;
                while (hasMore() && Character.isDigit(peek())) {
                    at++;
                }
                if (digits == at) {
                    at = exponent;
                }
            }
            if (start == at) {
                throw error("expected a number");
            }
            try {
                return Float.parseFloat(data.substring(start, at));
            } catch (NumberFormatException e) {
                throw error("invalid number", e);
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(
                    message + " at pathData index " + at);
        }

        private IllegalArgumentException error(String message, Throwable cause) {
            return new IllegalArgumentException(
                    message + " at pathData index " + at, cause);
        }
    }
}
