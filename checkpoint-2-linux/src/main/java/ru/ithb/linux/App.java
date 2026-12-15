package ru.ithb.linux;

/**
 * Простое приложение для контрольной точки по Linux/CI.
 * Собирается в исполняемый JAR, тестируется в пайплайне и публикуется как артефакт.
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        String name = args.length > 0 ? args[0] : "DevSecOps";
        System.out.println(greeting(name));
        System.out.println("2 + 3 = " + sum(2, 3));
    }

    public static String greeting(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return "Hello, " + name.trim() + "!";
    }

    public static int sum(int a, int b) {
        return a + b;
    }
}
