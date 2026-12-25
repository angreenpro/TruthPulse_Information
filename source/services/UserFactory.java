package services;

import abstracts.User;
import exceptions.InvalidUserDataException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import models.user.BotUser;
import models.user.FactCheckerUser;
import models.user.KOLUser;
import models.user.NormalUser;

/**
 * Simple Factory Pattern khởi tạo đúng lớp con của {@link User} từ một dòng dữ liệu cấu hình.
 * Định dạng hỗ trợ (dấu phân cách {@code |} hoặc {@code ,}, có thể có hoặc không tiền tố {@code USER}):
 * <ul>
 *     <li>{@code USER,NORMAL,username,alertness[,]}</li>
 *     <li>{@code USER,BOT,username,botNetworkTag[,shareProbWhenWarned]}</li>
 *     <li>{@code USER,KOL,username,alertness[,influenceBonus]}</li>
 *     <li>{@code USER,FACT_CHECKER,username,organization[,]}</li>
 * </ul>
 */
public class UserFactory {
    private static final UserFactory DEFAULT_FACTORY = new UserFactory();

    private final Long baseSeed;
    private final AtomicLong botSequence = new AtomicLong(0);

    public UserFactory() {
        this.baseSeed = null;
    }

    public UserFactory(long baseSeed) {
        this.baseSeed = baseSeed;
    }

    public static User createUser(String line) throws InvalidUserDataException {
        return DEFAULT_FACTORY.create(line);
    }

    public User create(String line) throws InvalidUserDataException {
        if (line == null || line.isBlank()) {
            throw new InvalidUserDataException("Dong du lieu User khong duoc rong");
        }

        String[] tokens = parseScenarioTokens(line);

        int start = (tokens.length > 0 && tokens[0].equalsIgnoreCase("USER")) ? 1 : 0;
        if (tokens.length < start + 3) {
            throw new InvalidUserDataException("Thieu truong du lieu User trong dong: " + line);
        }

        String roleType = tokens[start].toUpperCase(Locale.ROOT);
        String username = tokens[start + 1];

        return switch (roleType) {
            case "NORMAL", "NORMAL_USER" -> {
                ensureExactTokenCount(tokens, start + 3, line);
                int alertness = parseIntField(tokens[start + 2], "alertness", line);
                yield new NormalUser(username, alertness);
            }
            case "BOT", "BOT_USER" -> {
                if (tokens.length != start + 3 && tokens.length != start + 4) {
                    throw new InvalidUserDataException("Sai so luong cot cho BOT trong dong: " + line);
                }
                String tag = tokens[start + 2];
                Random rng = nextBotRandom();
                if (tokens.length == start + 4 && !tokens[start + 3].isBlank()) {
                    double shareProb = parseDoubleField(tokens[start + 3], "shareProbabilityWhenWarned", line);
                    yield new BotUser(username, tag, shareProb, rng);
                }
                yield new BotUser(username, tag, rng);
            }
            case "KOL", "KOL_USER" -> {
                if (tokens.length != start + 3 && tokens.length != start + 4) {
                    throw new InvalidUserDataException("Sai so luong cot cho KOL trong dong: " + line);
                }
                int alertness = parseIntField(tokens[start + 2], "alertness", line);
                if (tokens.length == start + 4 && !tokens[start + 3].isBlank()) {
                    int bonus = parseIntField(tokens[start + 3], "influenceBonus", line);
                    yield new KOLUser(username, alertness, bonus);
                }
                yield new KOLUser(username, alertness);
            }
            case "FACT_CHECKER", "FACTCHECKER" -> {
                ensureExactTokenCount(tokens, start + 3, line);
                String organization = tokens[start + 2];
                yield new FactCheckerUser(username, organization);
            }
            default -> throw new InvalidUserDataException("Loai tai khoan khong hop le: " + roleType);
        };
    }

    /**
     * Tách dòng dữ liệu kịch bản theo dấu {@code |} (nếu có) hoặc {@code ,},
     * đồng thời cắt các cột đệm rỗng ở cuối dòng (tương thích file CSV nhiều cột cố định).
     */
    public static String[] parseScenarioTokens(String line) {
        String delimiterRegex = line.contains("|") ? "\\|" : ",";
        String[] rawTokens = line.split(delimiterRegex, -1);
        String[] trimmed = new String[rawTokens.length];
        for (int i = 0; i < rawTokens.length; i++) {
            trimmed[i] = rawTokens[i].trim();
        }
        int end = trimmed.length;
        while (end > 0 && trimmed[end - 1].isEmpty()) {
            end--;
        }
        return Arrays.copyOf(trimmed, end);
    }

    private Random nextBotRandom() {
        if (baseSeed == null) {
            return new Random();
        }
        return new Random(baseSeed + botSequence.getAndIncrement());
    }

    private static void ensureExactTokenCount(String[] tokens, int expected, String line)
            throws InvalidUserDataException {
        if (tokens.length != expected) {
            throw new InvalidUserDataException(
                    "So luong cot khong hop le (ky vong " + expected + ", nhan " + tokens.length + "): " + line);
        }
    }

    private static int parseIntField(String value, String fieldName, String line)
            throws InvalidUserDataException {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidUserDataException(
                    "Gia tri so nguyen khong hop le cho '" + fieldName + "' tai dong: " + line, e);
        }
    }

    private static double parseDoubleField(String value, String fieldName, String line)
            throws InvalidUserDataException {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new InvalidUserDataException(
                    "Gia tri so thuc khong hop le cho '" + fieldName + "' tai dong: " + line, e);
        }
    }
}
