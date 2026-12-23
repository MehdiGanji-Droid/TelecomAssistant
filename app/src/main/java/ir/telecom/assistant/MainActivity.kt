package ir.telecom.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.lifecycleScope
import ir.telecom.assistant.data.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val db by lazy { AppDatabase.get(this) }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { TelecomApp(db) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelecomApp(db: AppDatabase) {
    var tab by remember { mutableStateOf("خانه") }
    val customers by db.customers().observeAll().collectAsState(initial = emptyList())
    val jobs by db.jobs().observeAll().collectAsState(initial = emptyList())
    val ledger by db.ledger().observeAll().collectAsState(initial = emptyList())
    var showCustomer by remember { mutableStateOf(false) }
    var showJob by remember { mutableStateOf(false) }
    var showLedger by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF176B61))) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("دستیار مخابرات", style = MaterialTheme.typography.titleLarge) }, actions = { Text("آفلاین", modifier = Modifier.padding(end = 16.dp), color = MaterialTheme.colorScheme.primary) }) },
            bottomBar = { NavigationBar { listOf("خانه", "مشترکین", "مأموریت‌ها", "حسابداری").forEach { label -> NavigationBarItem(selected = tab == label, onClick = { tab = label }, icon = { Icon(when(label){"خانه"->Icons.Default.Home;"مشترکین"->Icons.Default.People;"مأموریت‌ها"->Icons.Default.Assignment;else->Icons.Default.AccountBalanceWallet}, null) }, label = { Text(label) }) } } },
            floatingActionButton = { if(tab != "خانه") FloatingActionButton(onClick = { when(tab){"مشترکین"->showCustomer=true;"مأموریت‌ها"->showJob=true;"حسابداری"->showLedger=true} }) { Icon(Icons.Default.Add, "افزودن") } }
        ) { pad ->
            CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                when(tab) {
                    "خانه" -> HomeScreen(Modifier.padding(pad), customers.size, jobs.size, ledger)
                    "مشترکین" -> CustomerScreen(Modifier.padding(pad), customers)
                    "مأموریت‌ها" -> JobScreen(Modifier.padding(pad), jobs)
                    else -> LedgerScreen(Modifier.padding(pad), ledger)
                }
            }
        }
        if(showCustomer) CustomerDialog({showCustomer=false}) { n,m,l,a,c -> scope.launch { db.customers().insert(Customer(name=n,mobile=m,landline=l,address=a,city=c)) }; showCustomer=false }
        if(showJob) JobDialog({showJob=false}) { type,source,address,request -> scope.launch { db.jobs().insert(Job(type=type,source=source,address=address,requestNo=request)) }; showJob=false }
        if(showLedger) LedgerDialog({showLedger=false}) { title,amount,kind,source -> scope.launch { db.ledger().insert(LedgerEntry(title=title,amountToman=amount,kind=kind,source=source)) }; showLedger=false }
    }
}

@Composable fun HomeScreen(modifier: Modifier, customers:Int, jobs:Int, ledger:List<LedgerEntry>) {
    val income=ledger.filter{it.kind=="درآمد"}.sumOf{it.amountToman}; val expense=ledger.filter{it.kind=="هزینه"}.sumOf{it.amountToman}
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("نمای کلی", style=MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { StatCard("مشترکین",customers.toString(),Modifier.weight(1f)); StatCard("مأموریت‌ها",jobs.toString(),Modifier.weight(1f)) }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { StatCard("درآمد ثبت‌شده",money(income),Modifier.weight(1f)); StatCard("هزینه ثبت‌شده",money(expense),Modifier.weight(1f)) }
        ElevatedCard { Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) { Text("یادآوری نسخه اولیه", style=MaterialTheme.typography.titleMedium); Text("این نسخه هسته ثبت اطلاعات را فراهم می‌کند. اسکن فرم، پیامک بانکی و همگام‌سازی مخاطبین هنوز در این نسخه پیاده‌سازی نشده‌اند.") } }
    }
}
@Composable fun StatCard(title:String,value:String,modifier:Modifier=Modifier){ ElevatedCard(modifier){Column(Modifier.padding(14.dp)){Text(title,style=MaterialTheme.typography.bodyMedium);Text(value,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)}} }
@Composable fun CustomerScreen(modifier:Modifier,items:List<Customer>){ if(items.isEmpty()) Empty(modifier,"هنوز مشترکی ثبت نشده است") else LazyColumn(modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(items){ c-> ElevatedCard { Column(Modifier.fillMaxWidth().padding(14.dp)){Text(c.name,style=MaterialTheme.typography.titleMedium);Text("موبایل: ${c.mobile}");Text("تلفن ثابت: ${c.landline}");if(c.address.isNotBlank())Text(c.address) } } } } }
@Composable fun JobScreen(modifier:Modifier,items:List<Job>){ if(items.isEmpty()) Empty(modifier,"هنوز مأموریتی ثبت نشده است") else LazyColumn(modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(items){ j-> ElevatedCard { Column(Modifier.fillMaxWidth().padding(14.dp)){Text(j.type,style=MaterialTheme.typography.titleMedium);Text("منبع: ${j.source}  •  وضعیت: ${j.status}");Text("شماره درخواست: ${j.requestNo}");Text(j.address) } } } } }
@Composable fun LedgerScreen(modifier:Modifier,items:List<LedgerEntry>){ if(items.isEmpty()) Empty(modifier,"هنوز درآمد یا هزینه‌ای ثبت نشده است") else LazyColumn(modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(items){ e-> ElevatedCard { Row(Modifier.fillMaxWidth().padding(14.dp),horizontalArrangement=Arrangement.SpaceBetween){Column{Text(e.title,style=MaterialTheme.typography.titleMedium);Text("${e.kind} • ${e.source}")};Text(money(e.amountToman),color=MaterialTheme.colorScheme.primary)} } } } }
@Composable fun Empty(modifier:Modifier,message:String){Box(modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(message,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
fun money(v:Long) = "%,d تومان".format(v)

@Composable fun CustomerDialog(onDismiss:()->Unit,onSave:(String,String,String,String,String)->Unit){var n by remember{mutableStateOf("")};var m by remember{mutableStateOf("")};var l by remember{mutableStateOf("")};var a by remember{mutableStateOf("")};var c by remember{mutableStateOf("")}; AlertDialog(onDismissRequest=onDismiss,title={Text("ثبت مشترک")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Field("نام مشترک",n){n=it};Field("شماره موبایل",m){m=it};Field("شماره ثابت کامل",l){l=it};Field("آدرس",a){a=it};Field("شهر",c){c=it}}},confirmButton={TextButton(onClick={if(n.isNotBlank())onSave(n,m,l,a,c)}){Text("ثبت")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}}) }
@Composable fun JobDialog(onDismiss:()->Unit,onSave:(String,String,String,String)->Unit){var t by remember{mutableStateOf("نصب")};var s by remember{mutableStateOf("دفتر")};var a by remember{mutableStateOf("")};var r by remember{mutableStateOf("")}; AlertDialog(onDismissRequest=onDismiss,title={Text("ثبت مأموریت")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Field("نوع خدمت",t){t=it};Field("منبع کار: دفتر یا شخصی",s){s=it};Field("شماره درخواست",r){r=it};Field("آدرس",a){a=it}}},confirmButton={TextButton(onClick={onSave(t,s,a,r)}){Text("ثبت")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}}) }
@Composable fun LedgerDialog(onDismiss:()->Unit,onSave:(String,Long,String,String)->Unit){var t by remember{mutableStateOf("")};var a by remember{mutableStateOf("")};var k by remember{mutableStateOf("درآمد")};var s by remember{mutableStateOf("شخصی")}; AlertDialog(onDismissRequest=onDismiss,title={Text("ثبت مالی")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Field("عنوان",t){t=it};Field("مبلغ به تومان",a){a=it};Field("نوع: درآمد یا هزینه",k){k=it};Field("منبع: دفتر یا شخصی",s){s=it}}},confirmButton={TextButton(onClick={a.toLongOrNull()?.let{onSave(t,it,k,s)}}){Text("ثبت")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}}) }
@Composable fun Field(label:String,value:String,onChange:(String)->Unit){OutlinedTextField(value,onChange,label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth())}
