package app.routined

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.Composable

internal fun clockFormat(prefix:String,twelve:Boolean):DateTimeFormatter =
    DateTimeFormatter.ofPattern(prefix+if(twelve) "h:mm a" else "HH:mm",Locale.ENGLISH)
internal fun clockText(time:String,twelve:Boolean) = if(twelve) LocalTime.parse(time).format(clockFormat("",true)) else time
@Composable internal fun displayTime(time:Any)=clockText(time.toString(),LocalPlanner.current.twelve)
@Composable internal fun displayFormat(prefix:String="EEE, d MMM · ")=clockFormat(prefix,LocalPlanner.current.twelve)
