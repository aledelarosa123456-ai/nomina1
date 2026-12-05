package cu.nomina.app

import org.junit.Assert.assertEquals
import org.junit.Test

class CalcTest {
    @Test fun cess14000() = assertEquals(700.0, Calc.cess(14000.0), .001)
    @Test fun cess18500() = assertEquals(1100.0, Calc.cess(18500.0), .001)
    @Test fun iip4500() = assertEquals(37.2, Calc.progressive(4500.0), .001)
    @Test fun iip10500() = assertEquals(237.0, Calc.progressive(10500.0), .001)
    @Test fun iip18000() = assertEquals(687.0, Calc.progressive(18000.0), .001)
    @Test fun iip25000() = assertEquals(1337.0, Calc.progressive(25000.0), .001)
    @Test fun iip40000() = assertEquals(4087.0, Calc.progressive(40000.0), .001)
    @Test fun vacationAccrual() { val e=Employee(1,"A","1",24000.0); val p=Calc.payroll(e,"01/2027",24.0,0.0); assertEquals(2181.6,p.vacationAccrued,.01); assertEquals(2.1816,p.vacationDays,.0001) }
}
