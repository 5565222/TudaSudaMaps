package com.example.tudasudamaps.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.tudasudamaps.ml.tree.DecisionTreeBuilder
import com.example.tudasudamaps.ml.tree.DiningFeature
import com.example.tudasudamaps.ml.tree.DiningOption
import com.example.tudasudamaps.ml.tree.DiningSample
import com.example.tudasudamaps.ml.tree.PredictionResult
import com.example.tudasudamaps.ml.tree.TreeNode
import com.example.tudasudamaps.ml.tree.toDataSample
import com.example.tudasudamaps.models.Coworking
import com.example.tudasudamaps.models.FoodItem
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.models.Landmark
import com.example.tudasudamaps.models.MapPoint
import com.example.tudasudamaps.models.PriceLevel
import java.util.Calendar
import kotlin.math.sqrt

class AppState(
    initialPlaces: List<FoodPlace>,
    initialLandmarks: List<Landmark>,
    initialCoworkings: List<Coworking>,
    initialFoodItems: List<FoodItem>,
    initialDiningSamples: List<DiningSample>,
    val diningFeatures: List<DiningFeature>
) {
    var places by mutableStateOf(initialPlaces)
        private set
    var landmarks by mutableStateOf(initialLandmarks)
        private set
    var coworkings by mutableStateOf(initialCoworkings)
        private set
    var foodItems by mutableStateOf(initialFoodItems)
        private set
    var userPosition by mutableStateOf<MapPoint?>(null)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var selectedFoodIds by mutableStateOf<Set<Int>>(emptySet())
        private set
    var studentsCount by mutableIntStateOf(1)
        private set

    val diningTreeRoot: TreeNode = DecisionTreeBuilder.buildTree(
        samples = initialDiningSamples.map { it.toDataSample() },
        features = diningFeatures.map { it.key }
    )

    fun predictDining(answers: Map<String, String>): PredictionResult =
        DecisionTreeBuilder.predict(diningTreeRoot, answers)

    fun redactFavorite(placeId: Int) {
        places = places.map { place ->
            if (place.id == placeId) place.copy(isFavorite = !place.isFavorite) else place
        }
    }

    fun ratePlace(placeId: Int, rating: Float) {
        places = places.map { place ->
            if (place.id == placeId) {
                val newRatingCount = place.ratingCount + 1
                val newRating = (place.rating * place.ratingCount + rating) / newRatingCount
                place.copy(rating = newRating, ratingCount = newRatingCount)
            } else place
        }
    }

    fun redactLandmark(landmarkId: Int) {
        landmarks = landmarks.map { landmark ->
            if (landmark.id == landmarkId) landmark.copy(isSelected = !landmark.isSelected) else landmark
        }
    }

    fun redactFoodItem(foodId: Int) {
        selectedFoodIds = if (foodId in selectedFoodIds)
            selectedFoodIds - foodId
        else selectedFoodIds + foodId
    }

    fun updateUserPosition(x: Int, y: Int) {
        userPosition = MapPoint(x, y)
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun updateStudentsCount(count: Int) {
        studentsCount = count.coerceAtLeast(1)
    }

    val favoritePlaces: List<FoodPlace>
        get() = places.filter { it.isFavorite }

    val filteredPlaces: List<FoodPlace>
        get() = if (searchQuery.isEmpty()) places
        else places.filter { it.name.contains(searchQuery, ignoreCase = true) }

    val selectedFoodItems: List<FoodItem>
        get() = foodItems.filter { it.id in selectedFoodIds }

    val selectedLandmarks: List<Landmark>
        get() = landmarks.filter { it.isSelected }

    private fun distanceTo(place: FoodPlace, refX: Int, refY: Int): Double {
        val dx = (place.x - refX).toDouble()
        val dy = (place.y - refY).toDouble()
        return sqrt(dx * dx + dy * dy)
    }

    private fun opennessPenalty(place: FoodPlace): Double {
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val (openH, closeH) = place.getCurrentHours()
        val openMin = openH * 60
        val closeMin = closeH * 60
        return when {
            closeMin == 0 -> 1_000_000.0
            nowMinutes < openMin -> 500_000.0
            nowMinutes >= closeMin -> 1_000_000.0
            (closeMin - nowMinutes) < 60 -> -50_000.0
            else -> 0.0
        }
    }

    fun nearestRequiredPlaces(
        refX: Int = userPosition?.x ?: 0,
        refY: Int = userPosition?.y ?: 0
    ): List<FoodPlace> {
        val chosen = mutableMapOf<Int, FoodPlace>()
        val usedPlaceIds = mutableSetOf<Int>()
        for (item in selectedFoodItems) {
            val pool = places.filter { it.id in item.idFoodPlace && it.id !in usedPlaceIds }
                .ifEmpty { places.filter { it.id in item.idFoodPlace } }
            val best =
                pool.minByOrNull { distanceTo(it, refX, refY) + opennessPenalty(it) } ?: continue
            chosen[best.id] = best
            usedPlaceIds.add(best.id)
        }
        return chosen.values.toList()
    }

    val requiredPlaces: List<FoodPlace> get() = nearestRequiredPlaces()
}

fun createAppState() = AppState(
    initialPlaces = listOf(
        FoodPlace(
            id = 1,
            name = "Сибирские блины Ленина 36",
            x = 563,
            y = 578,
            weekdayOpen = 9,
            weekdayClose = 20,
            weekendOpen = 8,
            weekendClose = 20,
            menu = listOf(
                "Большой блин с маслом 65-00",
                "Блин с сочной ветчиной и сыром 200-00",
                "Блин Любимый с ветчиной 210-00",
                "Блин с копченым мясом 165-00",
                "Большой Боярский остренький 270-00",
                "Блин с домашним фаршем с жареным луком и специями 230-00",
                "Большой Мясной блин 270-00",
                "Блин со свининой с соусом Кимчи 240-00",
                "Блин Цезарь 240-00",
                "Блин с курицей в соусе Сацебели 230-00",
                "Блин-бургер с курицей 260-00",
                "Блин Шаурма 250-00",
                "Блин с Чахохбили 210-00",
                "Блин с грибным жульеном 200-00",
                "Блин Деревенский 190-00",
                "Блин Сельский 250-00",
                "Блин с красной икрой по-царски 330-00",
                "Блин Филадельфия 330-00",
                "Блин с бананом и шоколадом 200-00",
                "Блин по-венски с яблоком и лесными ягодами 170-00",
                "Блин с творогом 160-00",
                "Блин с вареной сгущенкой 150-00",
                "Блин с шоколадом 150-00",
                "Капучино 280мл 100-00",
                "Латте 300мл 100-00",
                "Эспрессо 60мл 80-00",
                "Американо 200мл 80-00",
                "Морс 500мл 110-00"
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 2,
            name = "Сыр-Бор московский тракт 2",
            x = 539,
            y = 437,
            weekdayOpen = 9,
            weekdayClose = 15,
            weekendOpen = 0,
            weekendClose = 0,
            menu = listOf(
                "Ассорти овощное 60-00",
                "Винегрет овощной 45-00",
                "Помидоры с сыром 65-00",
                "Салат Греческий 85-00",
                "Сырный суп-пюре 90-00",
                "Щи 60-00",
                "Горбуша Чудесница 150-00",
                "Котлета куриная 85-00",
                "Свинина отбивная 120-00",
                "Картофель по-деревенски 65-00",
                "Пюре картофельное 45-00"
            ),
            priceLevel = PriceLevel.Low
        ),
        FoodPlace(
            id = 3,
            name = "XO Bakery Ленина 36 к2",
            x = 486,
            y = 669,
            weekdayOpen = 8,
            weekdayClose = 19,
            weekendOpen = 9,
            weekendClose = 15,
            menu = listOf(
                "Эспрессо 45 мл 120-00",
                "Американо 200 мл 150-00",
                "Капучино 300 мл 180-00",
                "Латте 300 мл 195-00",
                "Раф 300 мл 230-00",
                "Флэт-Уайт 220 мл 170-00",
                "Матча (milk) 300 мл 235-00",
                "Какао 300 мл 160-00",
                "Морс 500 мл 110-00",
                "Чай 60-00",
                "Лимонад 400 мл 180-00"
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 4,
            name = "Столовая №1 Ленина 36 к1",
            x = 579,
            y = 612,
            weekdayOpen = 9,
            weekdayClose = 17,
            weekendOpen = 9,
            weekendClose = 16,
            menu = listOf(
                "Дебют салат 77-00",
                "Загадка салат 80-00",
                "Солянка по-домашнему 70-00",
                "Суп сырный 64-00",
                "Гречка отварная 42-00",
                "Картофельное пюре 46-00",
                "Котлета по-домашнему 85-00",
                "Грудка куриная с грибами и сыром 136-00",
                "Пангасиус жареный 120-00",
                "Чай в ассорт. пак 12-00",
                "Капучино 40-00",
                "Морс СМОРОДИНА 0,33 55-00"
            ),
            priceLevel = PriceLevel.Low
        ),
        FoodPlace(
            id = 5,
            name = "Минутка Ленина 36 к1",
            x = 579,
            y = 612,
            weekdayOpen = 10,
            weekdayClose = 17,
            weekendOpen = 0,
            weekendClose = 0,
            menu = listOf(
                "Каша рисовая 50 руб.",
                "Омлет с помидором 50 руб.",
                "Сырники (2 шт.) 110 руб.",
                "Студенческий обед 250 руб.",
                "Цезарь с цыпленком 115 руб.",
                "Суп дня 115 руб.",
                "Котлета домашняя 175 руб.",
                "Плов с курицей 175 руб.",
                "Эспрессо 100",
                "Латте 120",
                "Американо 60"
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 6,
            name = "Starbooks 36 к9",
            x = 545,
            y = 581,
            weekdayOpen = 8,
            weekdayClose = 19,
            weekendOpen = 8,
            weekendClose = 17,
            menu = listOf(
                "Американо 100 руб.",
                "Латте 120 руб.",
                "Капучино большой 130 руб.",
                "Флэт Уайт 130 руб.",
                "Апельсиновый раф 160 руб.",
                "Ванильный раф 160 руб.",
                "Какао 130 руб.",
                "Айс Латте 160 руб.",
                "Чай 40 руб."
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 7,
            name = "Научка ленина 34а",
            x = 767,
            y = 779,
            weekdayOpen = 9,
            weekdayClose = 20,
            weekendOpen = 10,
            weekendClose = 15,
            menu = listOf(),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 8,
            name = "Rostic's ленина 51а",
            x = 844,
            y = 630,
            weekdayOpen = 9,
            weekdayClose = 23,
            weekendOpen = 9,
            weekendClose = 23,
            menu = listOf(
                "Маэстро Бургер оригинальный 258 ₽",
                "Дабл чикен оригинальный 309 ₽",
                "Чизбургер 86 ₽",
                "Чикенбургер 72 ₽",
                "Шефролл оригинальный 217 ₽",
                "Ай-Ролл 66 ₽",
                "ЛанчБаскет 5 за 250 250 ₽",
                "Мой Баскет с крылышками 213 ₽",
                "Картофель фри 180 ₽",
                "Кофе Латте Халва от 174 ₽",
                "Маффин со сгущёнкой 133 ₽"
            ),
            priceLevel = PriceLevel.Low
        ),
        FoodPlace(
            id = 9,
            name = "Гербарий ленина 55",
            x = 862,
            y = 528,
            weekdayOpen = 9,
            weekdayClose = 23,
            weekendOpen = 9,
            weekendClose = 23,
            menu = listOf(
                "Ростбиф Вителло Тоннато 690 ₽",
                "Борщ 550 ₽",
                "Уха сливочная 450 ₽",
                "Том-Ям с курицей 550 ₽",
                "Спагетти Карбонара 450 ₽",
                "Котлеты из индейки 560 ₽",
                "Бефстроганов с белыми грибами 800 ₽",
                "Шашлык из свиной шеи 600 ₽",
                "Сырники 370 ₽"
            ),
            priceLevel = PriceLevel.High
        ),
        FoodPlace(
            id = 10,
            name = "Baba Roma ленина 63",
            x = 843,
            y = 422,
            weekdayOpen = 8,
            weekdayClose = 21,
            weekendOpen = 9,
            weekendClose = 20,
            menu = listOf(
                "Эспрессо 150мл 120 ₽",
                "Американо 350мл 130 ₽",
                "Латте 250мл 155 ₽",
                "Капучино 250мл 140 ₽",
                "Раф 250мл 190 ₽",
                "Флэт уайт 250мл 160 ₽",
                "Горячий шоколад 250мл 160 ₽",
                "Матча зеленая 350мл 190 ₽",
                "Молочный коктейль 300мл 160 ₽",
                "Чай Sigurd 90 ₽"
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 11,
            name = "Безумно.Крутая шаурма",
            x = 258,
            y = 356,
            weekdayOpen = 10,
            weekdayClose = 22,
            weekendOpen = 10,
            weekendClose = 22,
            menu = listOf(
                "Пикантная L 380 ₽",
                "Гавайская XL 470 ₽",
                "Сырная XL 450 ₽",
                "Фирменная XL 420 ₽",
                "Фирменная L 370 ₽",
                "Кавказская L 390 ₽",
                "Картофель по-деревенски 180 ₽",
                "Картофель фри 180 ₽",
                "Наггетсы 240 ₽"
            ),
            priceLevel = PriceLevel.Medium
        ),
        FoodPlace(
            id = 12,
            name = "Black grill",
            x = 1079,
            y = 1784,
            weekdayOpen = 10,
            weekdayClose = 22,
            weekendOpen = 10,
            weekendClose = 22,
            menu = listOf(
                "Фирменная BLACK GRILL (450гр.) 360 ₽",
                "Классическая (350гр.) 299 ₽",
                "Сырная (450гр) 325 ₽",
                "Острая (450гр) 335 ₽",
                "Студенческая (300 гр.) 260 ₽",
                "Картофель фри (120 гр.) 220 ₽",
                "Куриные наггетсы 250 ₽",
                "Американо (250 мл.) 85 ₽",
                "Капучино (250 мл.) 100 ₽",
                "Латте (250 мл.) 110 ₽",
                "Чай с лимоном 45 ₽"
            ),
            priceLevel = PriceLevel.Medium
        )
    ),
    initialLandmarks = listOf(
        Landmark(
            id = 1,
            name = "Главный корпус ТГУ",
            x = 652,
            y = 587,
            description = "В Томске к моменту открытия университета проживало всего около 30 тысяч человек. Проект главного здания университета разрабатывался в Петербурге с участием Д.И. Менделеева. 18 (30) сентября 1879 г. был окончательно утвержден к исполнению проект Сибирского Томского университета, выполненный академиком архитектуры А.К. Бруни. Воплощал проект в жизнь П.П. Наранович. 26 августа (7 сентября) 1880 г. состоялась церемония по поводу закладки главного здания Томского университета. Памятник федерального значения."
        ),
        Landmark(
            id = 2,
            name = "Научная библиотека",
            x = 767,
            y = 779,
            description = "14 (26) мая 1912 г. состоялась закладка здания библиотеки и актового зала Томского университета. В настоящее время в фондах библиотеки насчитывается около 4 млн экземпляров изданий. Памятник федерального значения."
        ),
        Landmark(
            id = 3,
            name = "Третий учебный корпус",
            x = 787,
            y = 803,
            description = "22 июля (3 августа) 1883 г. состоялась закладка Дома общежития на 75 мест для студентов. С 1946 г. – третий учебный корпус ТГУ. Памятник федерального значения."
        ),
        Landmark(
            id = 4,
            name = "Главный корпус СФТИ",
            x = 874,
            y = 662,
            description = "В 1838–1842 гг. было построено здание присутственных мест. СФТИ располагается в этом здании с 1928 г. Памятник федерального значения."
        ),
        Landmark(
            id = 5,
            name = "Забор Университетской рощи, Александровский бульвар",
            x = 803,
            y = 586,
            description = "В 1819 г. инженером Г.С. Батеньковым был составлен первый план рощи. В 1884 г. построена металлическая ограда на кирпичных столбах. Памятник федерального значения."
        ),
        Landmark(
            id = 13,
            name = "Памятник павшим в ВОВ",
            x = 704,
            y = 658,
            description = "9 мая 1967 г. был открыт памятник студентам и сотрудникам университета, погибшим во время Великой Отечественной войны."
        )
    ),
    initialCoworkings = listOf(
        Coworking(
            id = 1,
            name = "Читальный зал библиотеки",
            x = 20,
            y = 8,
            capacity = 50,
            comfort = 9
        )
    ),
    initialFoodItems = listOf(
        FoodItem(
            id = 1,
            name = "блины",
            price = 200,
            idFoodPlace = listOf(1)
        ),
        FoodItem(
            id = 2,
            name = "кофе дешевое",
            price = 70,
            idFoodPlace = listOf(1, 5, 12)
        ),
        FoodItem(
            id = 3,
            name = "кофе дорогое",
            price = 200,
            idFoodPlace = listOf(3, 6, 8, 10)
        ),
        FoodItem(
            id = 4,
            name = "шаурма",
            price = 300,
            idFoodPlace = listOf(8, 11, 12)
        )
    ),
    initialDiningSamples = listOf(
        DiningSample(
            "Главный корпус",
            "Низкий",
            "Средне",
            "Обед",
            "Готов ждать",
            "Хорошая",
            "Столовая №1"
        ),
        DiningSample("Главный корпус", "Низкий", "Мало", "Перекус", "Не готов", "Хорошая", "Ярче"),
        DiningSample(
            "Главный корпус",
            "Средний",
            "Мало",
            "Кофе",
            "Не готов",
            "Хорошая",
            "Кофе на остановке"
        ),
        DiningSample(
            "Второй корпус",
            "Средний",
            "Мало",
            "Кофе",
            "Готов ждать",
            "Хорошая",
            "Starbooks"
        ),
        DiningSample(
            "Второй корпус",
            "Низкий",
            "Очень мало",
            "Перекус",
            "Не готов",
            "Хорошая",
            "Автомат"
        ),
        DiningSample(
            "Центр кампуса",
            "Средний",
            "Мало",
            "Блины",
            "Готов ждать",
            "Хорошая",
            "Сибирские блины"
        ),
        DiningSample("Центр кампуса", "Низкий", "Мало", "Кофе", "Не готов", "Плохая", "Starbooks"),
        DiningSample(
            "Остановка",
            "Средний",
            "Средне",
            "Блины",
            "Готов ждать",
            "Хорошая",
            "Сибирские блины"
        ),
        DiningSample(
            "Остановка",
            "Без разницы",
            "Средне",
            "Обед",
            "Очередь не проблема",
            "Хорошая",
            "Гербарий"
        ),
        DiningSample(
            "Центр кампуса",
            "Без разницы",
            "Мало",
            "Кофе",
            "Не готов",
            "Плохая",
            "Baba Roma"
        )
    ),
    diningFeatures = listOf(
        DiningFeature(
            key = "Местоположение",
            label = "Где вы сейчас?",
            options = listOf(
                DiningOption("Главный корпус", "Главный корпус"),
                DiningOption("Второй корпус", "Второй корпус"),
                DiningOption("Центр кампуса", "Центр кампуса"),
                DiningOption("Остановка", "Остановка")
            )
        ),
        DiningFeature(
            key = "Бюджет",
            label = "Какой у вас бюджет?",
            options = listOf(
                DiningOption("Низкий", "Экономный (до 150 ₽)"),
                DiningOption("Средний", "Средний (150–400 ₽)"),
                DiningOption("Без разницы", "Без разницы")
            )
        ),
        DiningFeature(
            key = "Время",
            label = "Сколько у вас времени?",
            options = listOf(
                DiningOption("Очень мало", "Совсем мало (до 15 мин)"),
                DiningOption("Мало", "Немного (15–30 мин)"),
                DiningOption("Средне", "Достаточно (30+ мин)")
            )
        ),
        DiningFeature(
            key = "Еда",
            label = "Что хотите?",
            options = listOf(
                DiningOption("Кофе", "Кофе / напиток"),
                DiningOption("Перекус", "Перекусить"),
                DiningOption("Блины", "Блины"),
                DiningOption("Обед", "Полноценно поесть")
            )
        ),
        DiningFeature(
            key = "Очередь",
            label = "Готовы ли ждать в очереди?",
            options = listOf(
                DiningOption("Не готов", "Нет, спешу"),
                DiningOption("Готов ждать", "Могу немного подождать"),
                DiningOption("Очередь не проблема", "Очередь не проблема")
            )
        ),
        DiningFeature(
            key = "Погода",
            label = "Какая сейчас погода?",
            options = listOf(
                DiningOption("Хорошая", "Хорошая (могу пройтись)"),
                DiningOption("Плохая", "Плохая (далеко не пойду)")
            )
        )
    )
)

@Composable
fun rememberAppState(): AppState = remember { createAppState() }