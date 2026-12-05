package cu.nomina.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class Employee(val id: Long, val name: String, val ci: String, val rate: Double)
data class Entity(val name: String, val nit: String, val address: String)
data class Payroll(val id: Long, val period: String, val employeeId: Long, val days: Double, val vacationPaid: Double, val basic: Double, val vacationAccrued: Double, val vacationDays: Double, val cess: Double, val iip: Double, val net: Double, val employerBase: Double, val css: Double, val workforce: Double)
data class Vacation(val employeeId: Long, val days: Double, val amount: Double)

object Params {
    const val DAYS = 24.0
    const val VAC = 0.0909
    const val CSS = 0.125
    const val FT = 0.05
    const val TRANSFER_DISCOUNT = 0.03
}

object Calc {
    fun progressive(x0: Double): Double {
        val x = max(0.0, x0)
        val b = listOf(0.0 to 0.0, 3260.0 to .03, 9510.0 to .05, 15000.0 to .075, 20000.0 to .10, 25000.0 to .15, 30000.0 to .20)
        var t = 0.0
        for (i in 1 until b.size) { val from=b[i-1].first; val to=b[i].first; if (x>from) t += (min(x,to)-from)*b[i].second }
        if (x>30000) t += (x-30000)*.20
        return t
    }
    fun cess(x:Double) = min(x,15000.0)*.05 + max(0.0,x-15000.0)*.10
    fun payroll(e:Employee, period:String, days0:Double, vacPaid:Double):Payroll {
        val days=min(Params.DAYS,max(0.0,days0)); val basic=e.rate*days/Params.DAYS
        val vac=basic*Params.VAC; val vd=days*Params.VAC
        val taxable=basic+max(0.0,vacPaid); val cess=cess(taxable); val iip=progressive(taxable)
        val net=taxable-cess-iip; val base=basic+vac
        return Payroll(System.currentTimeMillis(),period,e.id,days,vacPaid,basic,vac,vd,cess,iip,net,base,base*Params.CSS,base*Params.FT)
    }
}

class Store(c:Context){
    private val p=c.getSharedPreferences("nomina_cuba_v4",Context.MODE_PRIVATE)
    private fun arr(k:String)=JSONArray(p.getString(k,"[]") ?: "[]")
    fun entity()=Entity(p.getString("entity_name", "") ?: "",p.getString("entity_nit", "") ?: "",p.getString("entity_address", "") ?: "")
    fun saveEntity(e:Entity){p.edit().putString("entity_name",e.name).putString("entity_nit",e.nit).putString("entity_address",e.address).apply()}
    fun employees():List<Employee>{ val a=arr("employees"); return buildList{for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Employee(o.getLong("id"),o.getString("name"),o.getString("ci"),o.getDouble("rate")))}}}
    fun saveEmployees(xs:List<Employee>){val a=JSONArray();xs.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("ci",it.ci).put("rate",it.rate))};p.edit().putString("employees",a.toString()).apply()}
    fun payrolls():List<Payroll>{val a=arr("payrolls");return buildList{for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Payroll(o.getLong("id"),o.getString("period"),o.getLong("eid"),o.getDouble("days"),o.getDouble("vp"),o.getDouble("basic"),o.getDouble("vac"),o.getDouble("vd"),o.getDouble("cess"),o.getDouble("iip"),o.getDouble("net"),o.getDouble("base"),o.getDouble("css"),o.getDouble("ft")))}}}
    fun savePayrolls(xs:List<Payroll>){val a=JSONArray();xs.forEach{a.put(JSONObject().put("id",it.id).put("period",it.period).put("eid",it.employeeId).put("days",it.days).put("vp",it.vacationPaid).put("basic",it.basic).put("vac",it.vacationAccrued).put("vd",it.vacationDays).put("cess",it.cess).put("iip",it.iip).put("net",it.net).put("base",it.employerBase).put("css",it.css).put("ft",it.workforce))};p.edit().putString("payrolls",a.toString()).apply()}
    fun vacation(id:Long)=JSONObject(p.getString("vac_$id","{}")?:"{}").let{Vacation(id,it.optDouble("days"),it.optDouble("amount"))}
    fun saveVacation(v:Vacation)=p.edit().putString("vac_${v.employeeId}",JSONObject().put("days",v.days).put("amount",v.amount).toString()).apply()
    fun addVacationAccrual(id:Long,days:Double,amount:Double){val v=vacation(id);saveVacation(Vacation(id,v.days+days,v.amount+amount))}
    fun backupJson():String{val ent=entity();val root=JSONObject().put("version",5).put("entity",JSONObject().put("name",ent.name).put("nit",ent.nit).put("address",ent.address)).put("employees",JSONArray(p.getString("employees","[]"))).put("payrolls",JSONArray(p.getString("payrolls","[]")));val vac=JSONObject();for(e in employees())vac.put(e.id.toString(),JSONObject(p.getString("vac_${e.id}","{}")?:"{}"));return root.put("vacations",vac).toString(2)}
    fun restoreJson(raw:String){val root=JSONObject(raw);p.edit().putString("employees",root.optJSONArray("employees")?.toString()?:"[]").putString("payrolls",root.optJSONArray("payrolls")?.toString()?:"[]").apply();val vac=root.optJSONObject("vacations");if(vac!=null)for(k in vac.keys())p.edit().putString("vac_$k",vac.getJSONObject(k).toString()).apply()}
}

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity:ComponentActivity(){override fun onCreate(b:Bundle?){super.onCreate(b);setContent{App(applicationContext)}}}

@Composable fun App(c:Context){
    val s=remember{Store(c)}; var employees by remember{mutableStateOf(s.employees())}; var payrolls by remember{mutableStateOf(s.payrolls())}; var tab by remember{mutableStateOf(0)}
    Scaffold(topBar={TopAppBar(title={Text("Titanium Nómina Lite")})}){pad->Column(Modifier.fillMaxSize().padding(pad).padding(8.dp)){Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(2.dp)){listOf("Inicio","Entidad","Trabajador","Nómina","Vacaciones","Reportes","ONAT","Parámetros").forEachIndexed{i,t->TextButton(onClick={tab=i}){Text(t,maxLines=1)}}}
        when(tab){0->Home(employees.size,payrolls.size,s,c);1->EntityScreen(s);2->Employees(employees,{e->if(employees.isEmpty()){employees=listOf(e);s.saveEmployees(employees)}},{e->employees=employees.filterNot{it.id==e.id};s.saveEmployees(employees)});3->PayrollScreen(employees,payrolls,s){payrolls=it;s.savePayrolls(it)};4->VacationScreen(employees,s);5->Reports(employees,payrolls);6->Onat(payrolls);7->Parameters()}
    }}}

@Composable fun EntityScreen(s:Store){
    val current=s.entity(); var name by remember{mutableStateOf(current.name)}; var nit by remember{mutableStateOf(current.nit)}; var address by remember{mutableStateOf(current.address)}; var msg by remember{mutableStateOf("")}
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){ Text("Datos de la entidad",style=MaterialTheme.typography.headlineSmall); OutlinedTextField(name,{name=it},label={Text("Nombre de la entidad")},modifier=Modifier.fillMaxWidth()); OutlinedTextField(nit,{nit=it},label={Text("NIT (opcional)")},modifier=Modifier.fillMaxWidth()); OutlinedTextField(address,{address=it},label={Text("Dirección (opcional)")},modifier=Modifier.fillMaxWidth()); Button(onClick={s.saveEntity(Entity(name.trim(),nit.trim(),address.trim()));msg="Datos guardados."},modifier=Modifier.fillMaxWidth()){Text("Guardar entidad")};Text(msg) }
}

@Composable fun Home(e:Int,p:Int,s:Store,c:Context){var status by remember{mutableStateOf("")};Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Titanium Nómina Lite",style=MaterialTheme.typography.headlineSmall);Text("Trabajador registrado: ${if(e==1) "Sí" else "No"}");Text("Nóminas guardadas: $p");HorizontalDivider();Text("Versión simplificada para una entidad y un trabajador. Incluye nómina, vacaciones, reportes, ONAT y respaldo JSON.");Button(onClick={val raw=s.backupJson();val i=Intent(Intent.ACTION_SEND).apply{type="application/json";putExtra(Intent.EXTRA_TEXT,raw)};c.startActivity(Intent.createChooser(i,"Compartir respaldo"));status="Respaldo listo para compartir."},Modifier.fillMaxWidth()){Text("Compartir respaldo JSON")};Text(status)}}}

@Composable fun Employees(xs:List<Employee>,add:(Employee)->Unit,del:(Employee)->Unit){var n by remember{mutableStateOf("")};var ci by remember{mutableStateOf("")};var r by remember{mutableStateOf("")};Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Trabajador único",style=MaterialTheme.typography.headlineSmall);OutlinedTextField(n,{n=it},label={Text("Nombre y apellidos")},modifier=Modifier.fillMaxWidth());OutlinedTextField(ci,{ci=it},label={Text("CI")},modifier=Modifier.fillMaxWidth());OutlinedTextField(r,{r=it},label={Text("Tarifa mensual CUP")},modifier=Modifier.fillMaxWidth());Button(onClick={r.replace(",",".").toDoubleOrNull()?.let{rate->if(n.isNotBlank()&&ci.isNotBlank()&&xs.isEmpty()){add(Employee(System.currentTimeMillis(),n,ci,rate));n="";ci="";r=""}}},enabled=xs.isEmpty(),modifier=Modifier.fillMaxWidth()){Text(if(xs.isEmpty()) "Guardar trabajador" else "Ya existe un trabajador registrado")};LazyColumn(verticalArrangement=Arrangement.spacedBy(5.dp)){items(xs,key={it.id}){e->Card(Modifier.fillMaxWidth()){Row(Modifier.fillMaxWidth().padding(9.dp),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(e.name);Text("CI ${e.ci} · ${money(e.rate)} CUP")};TextButton({del(e)}){Text("Eliminar")}}}}}}}

@Composable fun PayrollScreen(es:List<Employee>,saved:List<Payroll>,s:Store,onSave:(List<Payroll>)->Unit){var period by remember{mutableStateOf("01/2027")};var days by remember{mutableStateOf("24")};var msg by remember{mutableStateOf("")};val d=days.replace(",",".").toDoubleOrNull()?:0.0;Column(verticalArrangement=Arrangement.spacedBy(7.dp)){Text("Nómina por período",style=MaterialTheme.typography.headlineSmall);OutlinedTextField(period,{period=it},label={Text("Período MM/AAAA")},modifier=Modifier.fillMaxWidth());OutlinedTextField(days,{days=it},label={Text("Días a pagar (máx. 24)")},modifier=Modifier.fillMaxWidth());Button({if(es.isEmpty()){msg="Agrega empleados primero."}else{var list=saved.filterNot{it.period==period};es.forEach{e->val r=Calc.payroll(e,period,d,0.0);if(saved.none{it.period==period&&it.employeeId==e.id})s.addVacationAccrual(e.id,r.vacationDays,r.vacationAccrued);list=list+r};onSave(list);msg="Nómina de $period calculada para el trabajador."}},Modifier.fillMaxWidth()){Text("Calcular y guardar nómina")};Text(msg);Text("Se aplican 24 días, vacaciones 9,09 %, CESS progresivo e IIP progresivo. Las vacaciones pagadas se gravan solo con impuestos salariales.");LazyColumn{items(saved.filter{it.period==period}){p->val e=es.firstOrNull{it.id==p.employeeId};Card(Modifier.fillMaxWidth().padding(vertical=2.dp)){Column(Modifier.padding(8.dp)){Text(e?.name?:"Empleado");Text("Devengado ${money(p.basic)} · Neto ${money(p.net)}");Text("Vacaciones acumuladas ${money(p.vacationAccrued)} CUP · CSS empresa ${money(p.css)}")}}}}}}

@Composable fun VacationScreen(es:List<Employee>,s:Store){var eid by remember{mutableStateOf(es.firstOrNull()?.id)};var useD by remember{mutableStateOf("0")};var useA by remember{mutableStateOf("0")};var refresh by remember{mutableStateOf(0)};var msg by remember{mutableStateOf("")};val e=es.firstOrNull{it.id==eid};val v=e?.let{s.vacation(it.id)}?:Vacation(0,0.0,0.0);Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Submayor de vacaciones",style=MaterialTheme.typography.headlineSmall);Text("Saldo: ${fmt(v.days)} días · ${money(v.amount)} CUP");OutlinedTextField(useD,{useD=it},label={Text("Días disfrutados")},modifier=Modifier.fillMaxWidth());OutlinedTextField(useA,{useA=it},label={Text("Importe disfrutado CUP")},modifier=Modifier.fillMaxWidth());Button({val d=useD.replace(",",".").toDoubleOrNull()?:0.0;val a=useA.replace(",",".").toDoubleOrNull()?:0.0;if(e!=null&&d<=v.days&&a<=v.amount){s.saveVacation(Vacation(e.id,v.days-d,v.amount-a));refresh++;msg="Disfrute registrado."}else msg="El disfrute supera el saldo."},Modifier.fillMaxWidth()){Text("Registrar disfrute")};Text(msg);LazyColumn{items(es){x->Text("${x.name}: ${fmt(s.vacation(x.id).days)} días · ${money(s.vacation(x.id).amount)} CUP")}}}}

@Composable fun Reports(es:List<Employee>,ps:List<Payroll>){var period by remember{mutableStateOf("")};val f=ps.filter{period.isBlank()||it.period.contains(period,true)};Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Reportes",style=MaterialTheme.typography.headlineSmall);OutlinedTextField(period,{period=it},label={Text("Período (opcional)")},modifier=Modifier.fillMaxWidth());Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text("Resumen ${if(period.isBlank())"general" else period}");Text("Nóminas: ${f.size}");Text("Devengado: ${money(f.sumOf{it.basic})} CUP");Text("IIP: ${money(f.sumOf{it.iip})} CUP");Text("CESS: ${money(f.sumOf{it.cess})} CUP");Text("CSS 12,5 %: ${money(f.sumOf{it.css})} CUP");Text("FT 5 %: ${money(f.sumOf{it.workforce})} CUP")}};LazyColumn{items(f){p->Text("${p.period} · ${es.firstOrNull{it.id==p.employeeId}?.name?:"Empleado"} · Neto ${money(p.net)}")}}}}

@Composable fun Onat(ps:List<Payroll>){var period by remember{mutableStateOf("")};var method by remember{mutableStateOf("Banco")};var iipOn by remember{mutableStateOf(false)};var cessOn by remember{mutableStateOf(false)};var cssOn by remember{mutableStateOf(false)};var ftOn by remember{mutableStateOf(false)};val rows=ps.filter{period.isBlank()||it.period.contains(period,true)};val iip=rows.sumOf{it.iip};val cess=rows.sumOf{it.cess};val css=rows.sumOf{it.css};val ft=rows.sumOf{it.workforce};val selected=(if(iipOn)iip else 0.0)+(if(cessOn)cess else 0.0)+(if(cssOn)css else 0.0)+(if(ftOn)ft else 0.0);val discount=if(method=="Transfermóvil")selected*Params.TRANSFER_DISCOUNT else 0.0;Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("ONAT",style=MaterialTheme.typography.headlineSmall);OutlinedTextField(period,{period=it},label={Text("Período (opcional)")},modifier=Modifier.fillMaxWidth());Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){OutlinedButton({method="Banco"}){Text(if(method=="Banco")"✓ Banco" else "Banco")};OutlinedButton({method="Transfermóvil"}){Text(if(method=="Transfermóvil")"✓ Transfermóvil" else "Transfermóvil")}};Check("IIP",iip,iipOn){iipOn=it};Check("CESS",cess,cessOn){cessOn=it};Check("CSS 12,5 %",css,cssOn){cssOn=it};Check("Fuerza de Trabajo 5 %",ft,ftOn){ftOn=it};Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text("Total: ${money(iip+cess+css+ft)} CUP");Text("Descuento Transfermóvil: ${money(discount)} CUP");Text("A pagar: ${money(iip+cess+css+ft-discount)} CUP")}}}}

@Composable fun Check(name:String,value:Double,checked:Boolean,on:Boolean->Unit){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("$name: ${money(value)} CUP");Checkbox(checked,on)}}

@Composable fun Parameters(){Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Parámetros",style=MaterialTheme.typography.headlineSmall);Text("Días de cálculo: 24");Text("Acumulación de vacaciones: 9,09 %");Text("Seguridad Social empresa: 12,5 %");Text("Fuerza de Trabajo: 5 %");Text("CESS: 5 % hasta 15 000 CUP y 10 % sobre el exceso");Text("IIP progresivo: 0 %, 3 %, 5 %, 7,5 %, 10 %, 15 % y 20 % según escalas");Text("Transfermóvil: 3 % de descuento cuando el impuesto esté marcado para aplicar el beneficio.");Text("Estos valores están centralizados en Params para facilitar futuras actualizaciones normativas.")}}

fun money(x:Double)=String.format(Locale.US,"%,.2f",x);fun fmt(x:Double)=String.format(Locale.US,"%.2f",x)
