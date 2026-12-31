package app.routined

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

internal fun pillX(centers:List<Float>,page:Float):Float {
    val x=page.coerceIn(0f,centers.lastIndex.toFloat())
    val i=x.toInt()
    return centers[i]+(centers.getOrElse(i+1){centers[i]}-centers[i])*(x-i)
}

// Drive the actual scroll, including long jumps, so the indicator has no independent clock.
internal suspend fun PagerState.glide(page:Int) {
    if(layoutInfo.pageSize==0) { scrollToPage(page);return }
    scroll {
        val start=currentPage+currentPageOffsetFraction
        if(start==page.toFloat()) return@scroll
        updateTargetPage(page)
        val stride=layoutInfo.pageSize+layoutInfo.pageSpacing
        var consumed=0f
        animate(0f,(page-start)*stride,animationSpec=tween(280)) { value,_ ->
            consumed+=scrollBy(value-consumed)
        }
        updateCurrentPage(page,0f)
    }
}

@Composable internal fun SlidingBar(pager:PagerState,selected:Destination,go:(Destination)->Unit) {
    val colors=MaterialTheme.colorScheme
    val tabs=Destination.entries
    val centers=remember { mutableStateMapOf<Destination,Offset>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    fun center():Offset? {
        if(centers.size!=tabs.size) return centers[selected]
        return Offset(pillX(tabs.map { centers.getValue(it).x },pager.currentPage+pager.currentPageOffsetFraction),centers.getValue(selected).y)
    }
    NavigationBar(modifier=Modifier.onGloballyPositioned { origin=it.positionInRoot() }.drawBehind {
        val c=center()?.minus(origin) ?: return@drawBehind
        val w=32.dp.toPx();val h=16.dp.toPx()
        drawRoundRect(colors.primary,c-Offset(w,h),Size(2*w,2*h),CornerRadius(h))
    },containerColor=Color.Transparent,tonalElevation=0.dp) {
        tabs.forEach { tab ->
            NavigationBarItem(selected==tab,{go(tab)},icon={
                val painter=painterResource(tab.icon)
                Box(Modifier.size(23.dp).onGloballyPositioned { centers[tab]=it.positionInRoot()+it.size.let { s->Offset(s.width/2f,s.height/2f) } }) {
                    Icon(painter,null,Modifier.fillMaxSize(),tint=colors.onSurfaceVariant)
                    Icon(painter,null,Modifier.fillMaxSize().drawWithContent {
                        val icon=centers[tab] ?: return@drawWithContent
                        val c=(center() ?: return@drawWithContent)-icon+size.center
                        val w=32.dp.toPx();val h=16.dp.toPx()
                        if(c.x+w>0 && c.x-w<size.width) {
                            val mask=Path().apply { addRoundRect(RoundRect(c.x-w,c.y-h,c.x+w,c.y+h,CornerRadius(h))) }
                            clipPath(mask){ this@drawWithContent.drawContent() }
                        }
                    },tint=colors.onPrimary)
                }
            },label={Text(tab.label,style=MaterialTheme.typography.labelMedium)},
                colors=NavigationBarItemDefaults.colors(indicatorColor=Color.Transparent,selectedTextColor=colors.primary))
        }
    }
}
