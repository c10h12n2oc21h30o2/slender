package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;

/** Un intérprete del Molang que usa la figura del móvil: cuentas, comparaciones, ? : y asignar variables. Con float, como allí. */
final class Molang {
    final Map<String, Float> values = new HashMap<>();
    private String text;
    private int at;

    float run(String program) {
        this.text = program.replaceAll("\\s+", "").toLowerCase(java.util.Locale.ROOT);
        this.at = 0;
        float last = 0;
        while (this.at < this.text.length()) {
            last = this.statement();
            if (this.at < this.text.length() && !this.eat(";")) {
                throw new IllegalArgumentException("Sobra «" + this.text.substring(this.at) + "» en " + program);
            }
        }
        return last;
    }

    private float statement() {
        int start = this.at;
        String name = this.name();
        if (name.startsWith("variable.") && this.peek("=") && !this.peek("==")) {
            this.at++;
            float v = this.choice();
            this.values.put(name, v);
            return v;
        }
        this.at = start;
        return this.choice();
    }

    private float choice() {
        float test = this.logic();
        if (!this.eat("?")) {
            return test;
        }
        float yes = this.choice();
        this.need(":");
        float no = this.choice();
        return test != 0 ? yes : no;
    }

    private float logic() {
        float a = this.compare();
        while (true) {
            if (this.eat("&&")) {
                float b = this.compare();
                a = a != 0 && b != 0 ? 1 : 0;
            } else if (this.eat("||")) {
                float b = this.compare();
                a = a != 0 || b != 0 ? 1 : 0;
            } else {
                return a;
            }
        }
    }

    private float compare() {
        float a = this.sum();
        if (this.eat("<=")) {
            return a <= this.sum() ? 1 : 0;
        } else if (this.eat(">=")) {
            return a >= this.sum() ? 1 : 0;
        } else if (this.eat("==")) {
            return a == this.sum() ? 1 : 0;
        } else if (this.eat("!=")) {
            return a != this.sum() ? 1 : 0;
        } else if (this.eat("<")) {
            return a < this.sum() ? 1 : 0;
        } else if (this.eat(">")) {
            return a > this.sum() ? 1 : 0;
        }
        return a;
    }

    private float sum() {
        float a = this.product();
        while (true) {
            if (this.eat("+")) {
                a += this.product();
            } else if (this.eat("-")) {
                a -= this.product();
            } else {
                return a;
            }
        }
    }

    private float product() {
        float a = this.sign();
        while (true) {
            if (this.eat("*")) {
                a *= this.sign();
            } else if (this.eat("/")) {
                a /= this.sign();
            } else {
                return a;
            }
        }
    }

    private float sign() {
        return this.eat("-") ? -this.sign() : this.eat("!") ? this.sign() == 0 ? 1 : 0 : this.value();
    }

    private float value() {
        if (this.eat("(")) {
            float v = this.choice();
            this.need(")");
            return v;
        }
        int start = this.at;
        while (this.at < this.text.length() && (Character.isDigit(this.text.charAt(this.at)) || this.text.charAt(this.at) == '.')) {
            this.at++;
        }
        if (this.at > start) {
            return Float.parseFloat(this.text.substring(start, this.at));
        }
        String name = this.name();
        if (name.startsWith("math.")) {
            return this.function(name);
        }
        Float v = this.values.get(name);
        if (v == null) {
            throw new IllegalArgumentException("El móvil no conoce «" + name + "»: " + this.text);
        }
        return v;
    }

    private float function(String name) {
        this.need("(");
        float a = this.choice();
        float b = this.eat(",") ? this.choice() : Float.NaN;
        float c = this.eat(",") ? this.choice() : Float.NaN;
        this.need(")");
        return switch (name) {
            case "math.sin" -> (float) Math.sin(Math.toRadians(a));
            case "math.cos" -> (float) Math.cos(Math.toRadians(a));
            case "math.asin" -> (float) Math.toDegrees(Math.asin(a));
            case "math.atan2" -> (float) Math.toDegrees(Math.atan2(a, b));
            case "math.sqrt" -> (float) Math.sqrt(a);
            case "math.floor" -> (float) Math.floor(a);
            case "math.mod" -> a % b;
            case "math.min" -> Math.min(a, b);
            case "math.max" -> Math.max(a, b);
            case "math.clamp" -> Math.max(b, Math.min(c, a));
            default -> throw new IllegalArgumentException("Función sin poner aquí: " + name);
        };
    }

    private String name() {
        int start = this.at;
        while (this.at < this.text.length() && (Character.isLetterOrDigit(this.text.charAt(this.at)) || "._".indexOf(this.text.charAt(this.at)) >= 0)) {
            this.at++;
        }
        return this.text.substring(start, this.at);
    }

    private boolean peek(String what) {
        return this.text.startsWith(what, this.at);
    }

    private boolean eat(String what) {
        if (!this.peek(what)) {
            return false;
        }
        this.at += what.length();
        return true;
    }

    private void need(String what) {
        if (!this.eat(what)) {
            throw new IllegalArgumentException("Falta «" + what + "» en " + this.text.substring(0, this.at) + "‸" + this.text.substring(this.at));
        }
    }
}
