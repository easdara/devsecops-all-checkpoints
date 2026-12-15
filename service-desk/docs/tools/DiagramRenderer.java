import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Рендерер C4-диаграмм Service Desk в PNG.
 * Источник истины — docs/architecture.drawio; этот класс рисует те же
 * диаграммы программно, чтобы PNG можно было пересобрать без GUI.
 *
 * Запуск: java DiagramRenderer.java <output-dir>
 */
public final class DiagramRenderer {

    private static final Color PERSON = new Color(0x08, 0x42, 0x7B);
    private static final Color SYSTEM = new Color(0x11, 0x68, 0xBD);
    private static final Color CONTAINER = new Color(0x43, 0x8D, 0xD5);
    private static final Color COMPONENT = new Color(0x85, 0xBB, 0xF0);
    private static final Color DATABASE = new Color(0x1B, 0x5E, 0x20);
    private static final Color CACHE = new Color(0x8E, 0x3B, 0x46);
    private static final Color EXTERNAL = new Color(0x6B, 0x72, 0x80);
    private static final Color BG = Color.WHITE;
    private static final Color TEXT = Color.WHITE;
    private static final Color DARK_TEXT = new Color(0x0B, 0x2A, 0x4A);
    private static final Color ARROW = new Color(0x4B, 0x55, 0x63);
    private static final Color MUTED = new Color(0x64, 0x74, 0x8B);

    private record Box(int x, int y, int w, int h, String title, String type,
                       String detail, Color fill, Color text) {
    }

    private record Arrow(int x1, int y1, int x2, int y2, String label) {
    }

    private static Graphics2D g;

    public static void main(String[] args) throws Exception {
        File outDir = new File(args.length > 0 ? args[0] : ".");
        outDir.mkdirs();
        render(outDir, "c4-context.png", 1440, 900, "C4. Уровень 1 — Контекст системы Service Desk",
                contextBoxes(), contextArrows());
        render(outDir, "c4-container.png", 1600, 1000, "C4. Уровень 2 — Контейнеры Service Desk",
                containerBoxes(), containerArrows());
        render(outDir, "c4-component.png", 1600, 1000, "C4. Уровень 3 — Компоненты tickets-service",
                componentBoxes(), componentArrows());
        System.out.println("Диаграммы записаны в " + outDir.getAbsolutePath());
    }

    // ---------------------------------------------------------------- layout

    private static List<Box> contextBoxes() {
        List<Box> b = new ArrayList<>();
        b.add(new Box(70, 170, 250, 130, "Сотрудник", "[Person]",
                "Создаёт заявки и следит за их статусом", PERSON, TEXT));
        b.add(new Box(70, 430, 250, 130, "Сотрудник поддержки", "[Person]",
                "Обрабатывает заявки, меняет статусы", PERSON, TEXT));
        b.add(new Box(1120, 170, 250, 130, "Администратор", "[Person]",
                "Разворачивает и сопровождает систему", PERSON, TEXT));
        b.add(new Box(470, 280, 500, 290, "Service Desk", "[Software System]",
                "Обработка ИТ-заявок: пользователи, заявки,\n"
                        + "уведомления. Единая точка входа — API Gateway.",
                SYSTEM, TEXT));
        b.add(new Box(470, 690, 500, 130, "GitLab CI/CD", "[External System]",
                "Сборка, тесты и деплой контейнеров на VM", EXTERNAL, TEXT));
        return b;
    }

    private static List<Arrow> contextArrows() {
        List<Arrow> a = new ArrayList<>();
        a.add(new Arrow(320, 235, 468, 340, "Создаёт заявки,\nсмотрит статус"));
        a.add(new Arrow(320, 495, 468, 470, "Обрабатывает\nзаявки"));
        a.add(new Arrow(1120, 235, 972, 340, "Администрирует"));
        a.add(new Arrow(720, 690, 720, 572, "Собирает и деплоит"));
        return a;
    }

    private static List<Box> containerBoxes() {
        List<Box> b = new ArrayList<>();
        b.add(new Box(40, 420, 230, 140, "Сотрудник", "[Person]",
                "Браузер / curl / Postman", PERSON, TEXT));
        b.add(new Box(330, 410, 260, 160, "API Gateway", "[Nginx]",
                "nginx:1.27-alpine\nпорт 8080", CONTAINER, TEXT));
        b.add(new Box(700, 120, 280, 140, "users-service", "[Spring Boot]",
                "Java 17, порт 8081\nCRUD пользователей", CONTAINER, TEXT));
        b.add(new Box(700, 400, 280, 140, "tickets-service", "[Spring Boot]",
                "Java 17, порт 8082\nCRUD заявок, кэш, события", CONTAINER, TEXT));
        b.add(new Box(700, 680, 280, 140, "notifications-service", "[Spring Boot]",
                "Java 17, порт 8083\nЖурнал уведомлений", CONTAINER, TEXT));
        b.add(new Box(1200, 120, 280, 140, "PostgreSQL 16", "[Database]",
                "БД app, пользователь postgres\nvolume db_data", DATABASE, TEXT));
        b.add(new Box(1200, 520, 280, 140, "Redis 7", "[Cache]",
                "Кэш списков заявок\nTTL 60 секунд", CACHE, TEXT));
        b.add(new Box(330, 780, 260, 140, "GitLab CI/CD", "[External System]",
                "test -> build -> docker -> deploy", EXTERNAL, TEXT));
        return b;
    }

    private static List<Arrow> containerArrows() {
        List<Arrow> a = new ArrayList<>();
        a.add(new Arrow(270, 470, 328, 470, "HTTP/JSON"));
        a.add(new Arrow(590, 440, 698, 250, "/api/users"));
        a.add(new Arrow(590, 480, 698, 470, "/api/tickets"));
        a.add(new Arrow(590, 530, 698, 720, "/api/notifications"));
        a.add(new Arrow(980, 200, 1198, 200, "JDBC"));
        a.add(new Arrow(980, 470, 1198, 220, "JDBC"));
        a.add(new Arrow(980, 730, 1198, 240, "JDBC"));
        a.add(new Arrow(980, 500, 1198, 570, "кэш"));
        a.add(new Arrow(840, 400, 840, 262, "проверка\nпользователя"));
        a.add(new Arrow(980, 540, 980, 678, "события заявок"));
        a.add(new Arrow(460, 778, 460, 572, "docker compose up --build"));
        return a;
    }

    private static List<Box> componentBoxes() {
        List<Box> b = new ArrayList<>();
        b.add(new Box(50, 430, 220, 130, "API Gateway", "[Nginx]",
                "Единая точка входа", CONTAINER, TEXT));

        // boundary ticket-service: 330..1230, 120..820
        b.add(new Box(390, 190, 330, 120, "TicketController", "[REST Controller]",
                "/api/tickets\nGET POST PUT PATCH DELETE", COMPONENT, DARK_TEXT));
        b.add(new Box(390, 390, 330, 130, "TicketService", "[Service]",
                "Бизнес-логика, кэш,\nсобытия для уведомлений", COMPONENT, DARK_TEXT));
        b.add(new Box(390, 620, 330, 120, "TicketRepository", "[Spring Data JPA]",
                "Доступ к таблице tickets", COMPONENT, DARK_TEXT));
        b.add(new Box(810, 190, 330, 120, "UserClient", "[HTTP client]",
                "GET /api/users/{id}", COMPONENT, DARK_TEXT));
        b.add(new Box(810, 390, 330, 130, "NotificationClient", "[HTTP client]",
                "POST /api/notifications\n(ошибки не ломают заявку)", COMPONENT, DARK_TEXT));
        b.add(new Box(810, 610, 330, 110, "TicketCache", "[Redis cache]",
                "Списки заявок, TTL 60 с", COMPONENT, DARK_TEXT));

        b.add(new Box(1320, 170, 240, 120, "users-service", "[Container]",
                ":8081", CONTAINER, TEXT));
        b.add(new Box(1320, 400, 240, 120, "notifications-service", "[Container]",
                ":8083", CONTAINER, TEXT));
        b.add(new Box(1320, 640, 240, 120, "PostgreSQL 16", "[Database]",
                "БД app", DATABASE, TEXT));
        b.add(new Box(810, 850, 330, 100, "Redis 7", "[Cache]",
                "service-desk-redis", CACHE, TEXT));
        return b;
    }

    private static List<Arrow> componentArrows() {
        List<Arrow> a = new ArrayList<>();
        a.add(new Arrow(270, 480, 388, 300, "HTTP"));
        a.add(new Arrow(555, 312, 555, 388, ""));
        a.add(new Arrow(555, 522, 555, 618, ""));
        a.add(new Arrow(722, 460, 808, 280, "проверка\nпользователя"));
        a.add(new Arrow(722, 470, 808, 460, "событие"));
        a.add(new Arrow(722, 500, 808, 650, "кэш"));
        a.add(new Arrow(555, 738, 1318, 752, "JDBC"));
        a.add(new Arrow(1140, 250, 1318, 230, "HTTP"));
        a.add(new Arrow(1140, 460, 1318, 460, "HTTP"));
        a.add(new Arrow(975, 715, 975, 848, ""));
        return a;
    }

    // -------------------------------------------------------------- rendering

    private static void render(File dir, String name, int w, int h, String title,
                               List<Box> boxes, List<Arrow> arrows) throws Exception {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(BG);
        g.fillRect(0, 0, w, h);

        g.setColor(new Color(0x0F, 0x17, 0x2A));
        g.setFont(new Font("Segoe UI", Font.BOLD, 28));
        drawCentered(title, w / 2, 60);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        g.setColor(MUTED);
        drawCentered("Service Desk · ИТ-заявки · версия 1.0", w / 2, 92);

        // boundary for component diagram
        if (name.startsWith("c4-component")) {
            RoundRectangle2D boundary = new RoundRectangle2D.Double(330, 120, 900, 700, 18, 18);
            g.setColor(new Color(0xF1, 0xF5, 0xF9));
            g.fill(boundary);
            g.setColor(new Color(0xCB, 0xD5, 0xE1));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10f, new float[]{8f, 6f}, 0f));
            g.draw(boundary);
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(0x33, 0x41, 0x55));
            g.setFont(new Font("Segoe UI", Font.BOLD, 18));
            g.drawString("tickets-service [Container: Spring Boot]", 360, 155);
        }

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(MUTED);
        g.drawString("Сплошные стрелки — синхронные HTTP/JDBC-вызовы. Источник: docs/architecture.drawio", 40, h - 32);

        for (Arrow arrow : arrows) {
            drawArrow(arrow);
        }
        for (Box box : boxes) {
            drawBox(box);
        }

        g.dispose();
        ImageIO.write(image, "png", new File(dir, name));
    }

    private static void drawBox(Box box) {
        RoundRectangle2D r = new RoundRectangle2D.Double(box.x, box.y, box.w, box.h, 16, 16);
        g.setColor(new Color(0, 0, 0, 26));
        g.fill(new RoundRectangle2D.Double(box.x + 4, box.y + 5, box.w, box.h, 16, 16));
        g.setColor(box.fill);
        g.fill(r);

        boolean dark = box.text.equals(DARK_TEXT);
        g.setColor(box.text);
        g.setFont(new Font("Segoe UI", Font.BOLD, 20));
        drawCentered(box.title, box.x + box.w / 2, box.y + 34, box.w - 24);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(dark ? new Color(0x33, 0x4E, 0x68) : new Color(0xDD, 0xE8, 0xF5));
        drawCentered(box.type, box.x + box.w / 2, box.y + 56, box.w - 24);

        g.setColor(box.text);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        String[] lines = box.detail.split("\n");
        int y = box.y + 80;
        for (String line : lines) {
            drawCentered(line, box.x + box.w / 2, y, box.w - 24);
            y += 20;
        }
    }

    private static void drawCentered(String text, int cx, int baseline) {
        drawCentered(text, cx, baseline, Integer.MAX_VALUE);
    }

    private static void drawCentered(String text, int cx, int baseline, int maxWidth) {
        FontMetrics fm = g.getFontMetrics();
        String value = text;
        if (fm.stringWidth(value) > maxWidth) {
            while (value.length() > 4 && fm.stringWidth(value + "…") > maxWidth) {
                value = value.substring(0, value.length() - 1);
            }
            value = value + "…";
        }
        g.drawString(value, cx - fm.stringWidth(value) / 2, baseline);
    }

    private static void drawArrow(Arrow arrow) {
        Graphics2D old = (Graphics2D) g.create();
        old.setColor(ARROW);
        old.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        old.drawLine(arrow.x1, arrow.y1, arrow.x2, arrow.y2);

        double angle = Math.atan2(arrow.y2 - arrow.y1, arrow.x2 - arrow.x1);
        int size = 12;
        Path2D head = new Path2D.Double();
        head.moveTo(arrow.x2, arrow.y2);
        head.lineTo(arrow.x2 - size * Math.cos(angle - Math.PI / 7),
                arrow.y2 - size * Math.sin(angle - Math.PI / 7));
        head.lineTo(arrow.x2 - size * Math.cos(angle + Math.PI / 7),
                arrow.y2 - size * Math.sin(angle + Math.PI / 7));
        head.closePath();
        old.fill(head);

        if (!arrow.label().isEmpty()) {
            old.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            FontMetrics fm = old.getFontMetrics();
            String[] lines = arrow.label().split("\n");
            int width = 0;
            for (String line : lines) {
                width = Math.max(width, fm.stringWidth(line));
            }
            int mx = (arrow.x1 + arrow.x2) / 2;
            int my = (arrow.y1 + arrow.y2) / 2;
            int boxW = width + 12;
            int boxH = lines.length * 16 + 6;
            old.setColor(new Color(255, 255, 255, 235));
            old.fillRoundRect(mx - boxW / 2, my - boxH / 2, boxW, boxH, 8, 8);
            old.setColor(ARROW);
            int ty = my - boxH / 2 + 15;
            for (String line : lines) {
                old.drawString(line, mx - fm.stringWidth(line) / 2, ty);
                ty += 16;
            }
        }
        old.dispose();
    }
}
