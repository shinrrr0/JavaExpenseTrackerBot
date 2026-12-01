package bot;

import bot.gateway.PengradGateway;
import bot.gateway.TelegramGateway;
import bot.storage.ExpenseStorage;
import bot.storage.FileStorage;

import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        String token = System.getenv("BOT_TOKEN");

        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Не задана переменная окружения BOT_TOKEN");
        }

        TelegramGateway gateway = new PengradGateway(token);

        ExpenseStorage storage;

        try {
            storage = new FileStorage();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось создать каталог для хранения расходов", e);
        }

        Bot bot = new Bot(gateway, storage);
        bot.start();
    }
}


// интерфейсы для работы с файлами
// прослойка между библиотекой и ботом
// абстрактный класс input
// валидация expense на уровне класса
// '/' проверка, что ктаегроия не начинается со слэша
// комментарии к методам интерфейса, рекордам
//