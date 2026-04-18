package com.example.tudasudamaps.ui.theme.decisiontree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.tree.DecisionTreeBuilder
import com.example.tudasudamaps.ml.tree.DiningFeature
import com.example.tudasudamaps.ml.tree.PredictionResult
import com.example.tudasudamaps.ml.tree.TreeNode
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.TsuBlue
import com.example.tudasudamaps.ui.theme.TsuDark

private enum class TreeScreenState { INPUT, SURVEY, RESULT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecisionTreeScreen(appState: AppState, onBack: () -> Unit) {
    var screenState by remember { mutableStateOf(TreeScreenState.INPUT) }
    var csvInput by remember {
        mutableStateOf(
            "Местоположение,Бюджет,Время,Еда,Очередь,Погода,Заведение\n" +
                    "Главный корпус,Низкий,Средне,Обед,Готов ждать,Хорошая,Столовая №1\n" +
                    "Главный корпус,Низкий,Мало,Перекус,Не готов,Хорошая,Ярче\n" +
                    "Главный корпус,Средний,Мало,Кофе,Не готов,Хорошая,Кофе на остановке\n" +
                    "Второй корпус,Средний,Мало,Кофе,Готов ждать,Хорошая,Starbooks\n" +
                    "Второй корпус,Низкий,Очень мало,Перекус,Не готов,Хорошая,Автомат\n" +
                    "Центр кампуса,Средний,Мало,Блины,Готов ждать,Хорошая,Сибирские блины\n" +
                    "Центр кампуса,Низкий,Мало,Кофе,Не готов,Плохая,Starbooks\n" +
                    "Остановка,Средний,Средне,Блины,Готов ждать,Хорошая,Сибирские блины\n" +
                    "Остановка,Без разницы,Средне,Обед,Очередь не проблема,Хорошая,Гербарий\n" +
                    "Центр кампуса,Без разницы,Мало,Кофе,Не готов,Плохая,Baba Roma"
        )
    }
    var optimizeTree by remember { mutableStateOf(false) }
    var dynamicFeatures by remember { mutableStateOf<List<DiningFeature>>(emptyList()) }
    var treeRoot by remember { mutableStateOf<TreeNode?>(null) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var result by remember { mutableStateOf<PredictionResult?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.decision_tree_title)) },
                navigationIcon = {
                    IconButton(onClick = {
                        when (screenState) {
                            TreeScreenState.INPUT -> onBack()
                            TreeScreenState.SURVEY -> {
                                if (stepIndex > 0) stepIndex-- else screenState =
                                    TreeScreenState.INPUT
                            }

                            TreeScreenState.RESULT -> screenState = TreeScreenState.SURVEY
                        }
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (screenState) {
                TreeScreenState.INPUT -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 100.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = {
                                    dynamicFeatures = appState.diningFeatures
                                    treeRoot = appState.diningTreeRoot
                                    stepIndex = 0; answers = emptyMap()
                                    screenState = TreeScreenState.SURVEY
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TsuBlue)
                            ) { Text(stringResource(R.string.decision_tree_start)) }
                        }

                        item {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        }

                        item {
                            Text(
                                stringResource(R.string.decision_tree_load_csv),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = csvInput,
                                onValueChange = { csvInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                            )
                        }

                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = optimizeTree,
                                    onCheckedChange = { optimizeTree = it })
                                Text(stringResource(R.string.decision_tree_optimize))
                            }
                        }

                        item {
                            Button(
                                onClick = {
                                    val (samples, features) = DecisionTreeBuilder.parseCsv(csvInput)
                                    dynamicFeatures = features
                                    treeRoot = DecisionTreeBuilder.buildTree(
                                        samples,
                                        features.map { it.key },
                                        maxDepth = if (optimizeTree) 3 else 10
                                    )
                                    stepIndex = 0; answers = emptyMap()
                                    screenState = TreeScreenState.SURVEY
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                            ) { Text(stringResource(R.string.decision_tree_build_from_csv)) }
                        }
                    }
                }

                TreeScreenState.SURVEY -> {
                    val feature = dynamicFeatures[stepIndex]
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            LinearProgressIndicator(
                                progress = { (stepIndex + 1).toFloat() / dynamicFeatures.size },
                                modifier = Modifier.fillMaxWidth(),
                                color = TsuBlue
                            )
                        }

                        item {
                            Text(feature.label, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }

                        items(feature.options.size) { index ->
                            val option = feature.options[index]
                            val isSelected = answers[feature.key] == option.key
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        answers = answers + (feature.key to option.key)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) TsuBlue.copy(0.1f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) TsuBlue else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option.label, Modifier.weight(1f))
                                    if (isSelected) Icon(Icons.Default.Check, null, tint = TsuBlue)
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = {
                                    if (stepIndex < dynamicFeatures.size - 1) {
                                        stepIndex++
                                    } else {
                                        result = treeRoot?.let {
                                            DecisionTreeBuilder.predict(
                                                it,
                                                answers
                                            )
                                        }
                                        screenState = TreeScreenState.RESULT
                                    }
                                },
                                enabled = answers.containsKey(feature.key),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TsuBlue)
                            ) {
                                Text(
                                    if (stepIndex < dynamicFeatures.size - 1) stringResource(R.string.decision_tree_next) else stringResource(
                                        R.string.decision_tree_result
                                    )
                                )
                            }
                        }
                    }
                }

                TreeScreenState.RESULT -> {
                    result?.let { res ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = TsuBlue)) {
                                    Column(
                                        Modifier
                                            .padding(24.dp)
                                            .fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            stringResource(R.string.decision_tree_recommendation),
                                            color = Color.White
                                        )
                                        Text(
                                            res.label,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    stringResource(R.string.decision_tree_decision_path),
                                    Modifier.padding(vertical = 12.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            itemsIndexed(res.path) { index, step ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .background(TsuDark, RoundedCornerShape(12.dp)),
                                        Alignment.Center
                                    ) {
                                        Text("${index + 1}", color = Color.White, fontSize = 12.sp)
                                    }
                                    Column(Modifier.padding(start = 12.dp)) {
                                        Text(step.first, fontSize = 12.sp, color = Color.Gray)
                                        Text(step.second, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            item {
                                Button(
                                    onClick = { screenState = TreeScreenState.INPUT },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) { Text(stringResource(R.string.decision_tree_again)) }
                            }
                        }
                    }
                }
            }
        }
    }
}