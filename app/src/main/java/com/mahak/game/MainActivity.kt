package com.mahak.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.min

private val gold=Color(0xFFFFC52E)
private val cyan=Color(0xFF27DFFF)
private val letters=listOf("ب","ا","م","ر","ک","خ")
private val points=listOf(.50f to .19f,.78f to .37f,.78f to .68f,.50f to .83f,.22f to .68f,.22f to .37f)

class MainActivity:ComponentActivity(){
 @Suppress("DEPRECATION")
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.decorView.systemUiVisibility=(android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
  requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
  setContent { Mahak() }
 }
}

@Composable private fun Mahak(){
 var page by remember{mutableStateOf("home")}
 var coins by remember{mutableIntStateOf(1000)}
 var stage by remember{mutableIntStateOf(1)}
 Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF087BD2),Color(0xFF07509D),Color(0xFF041B4A))))){
  if(page=="home") HomeScenery() else Scenery()
  when(page){
   "home"->Home(coins,{page="game"},{page="help"},{coins+=25},{page="settings"})
   "game"->Game(stage,coins,{coins=it},{page="home"},{stage++;page="game"})
   "help"->Info("آموزش بازی","حروف طلایی را با کشیدن انگشت به هم وصل کن و کلمه‌های درست را پیدا کن."){page="home"}
   else->Info("تنظیمات","نسخه آزمایشی مَحَک"){page="home"}
  }
 }
}

@Composable private fun HomeScenery(){
 Image(painter=painterResource(id=R.drawable.mahak_home_background),contentDescription="پس‌زمینه صفحه شروع بازی مَحَک",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
}

@Composable private fun Scenery(){
 Canvas(Modifier.fillMaxSize()){
  val w=size.width;val h=size.height
  val mountain=Path().apply{moveTo(0f,h*.48f);lineTo(w*.2f,h*.26f);lineTo(w*.36f,h*.44f);lineTo(w*.53f,h*.16f);lineTo(w*.76f,h*.43f);lineTo(w,h*.25f);lineTo(w,h);lineTo(0f,h);close()}
  drawPath(mountain,Brush.verticalGradient(listOf(Color(0xFF8CEBFF),Color(0xFF174A91)),h*.15f,h*.85f))
  val c=Offset(w*.5f,h*.57f)
  drawCircle(Color(0xFF064A9E).copy(alpha=.65f),w*.34f,c)
  drawCircle(cyan.copy(alpha=.85f),w*.34f,c,style=Stroke(w*.012f))
  drawCircle(Color(0xFF1B9BEA).copy(alpha=.4f),w*.29f,c)
  drawCircle(cyan.copy(alpha=.8f),w*.29f,c,style=Stroke(w*.008f))
  for(i in 0..11){val a=i*Math.PI/6;drawCircle(cyan,w*.014f,Offset(c.x+kotlin.math.cos(a).toFloat()*w*.34f,c.y+kotlin.math.sin(a).toFloat()*w*.34f))}
  drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color(0xFF03183E).copy(alpha=.75f)),h*.68f,h),size=androidx.compose.ui.geometry.Size(w,h*.32f),topLeft=Offset(0f,h*.68f))
 }
}

@Composable private fun Home(coins:Int,start:()->Unit,help:()->Unit,daily:()->Unit,settings:()->Unit){
 Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
   Panel{Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("👤 مهمان عزیز",color=Color.White,fontWeight=FontWeight.Bold);Text("⭐ ۰",color=gold)}}
   Column(horizontalAlignment=Alignment.End){Panel{Text("🪙 $coins  ➕",Modifier.padding(12.dp),color=Color.White,fontWeight=FontWeight.Bold)};Spacer(Modifier.height(6.dp));GameButton("⚙",Color(0xFF354D89),settings,Modifier.size(48.dp))}
  }
  Spacer(Modifier.weight(1.8f))
  GameButton("▶  شروع بازی",Color(0xFFFFB900),start,Modifier.fillMaxWidth().height(76.dp),true,28)
  Spacer(Modifier.height(14.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
   GameButton("📖\nآموزش بازی",Color(0xFF078DEB),help,Modifier.weight(1f).height(100.dp),font=18)
   GameButton("🎁\nجوایز روزانه",Color(0xFF48C927),daily,Modifier.weight(1f).height(100.dp),font=18)
  }
  Spacer(Modifier.weight(.5f))
 }
}

@Composable private fun Game(stage:Int,coins:Int,setCoins:(Int)->Unit,back:()->Unit,next:()->Unit){
 val answers= remember{mutableStateListOf<String>()}
 var selected by remember{mutableStateOf(listOf<Int>())}
 var won by remember{mutableStateOf(false)}
 val valid=setOf("مبارک","بار","کار","بام","رام")
 Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=14.dp, vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
   GameButton("Ⅱ",Color(0xFF1768C5),back,Modifier.size(48.dp))
   Panel{Text("مرحله  $stage",Modifier.padding(horizontal=20.dp,vertical=10.dp),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)}
   Panel{Text("🪙 $coins",Modifier.padding(10.dp),color=Color.White,fontWeight=FontWeight.Bold)}
  }
  Spacer(Modifier.height(12.dp))
  Panel{Text("کلمات را با کشیدن انگشت به هم وصل کن تا کلمه بسازی.",Modifier.padding(12.dp),color=Color.White,textAlign=TextAlign.Center,fontWeight=FontWeight.Bold)}
  Spacer(Modifier.weight(.2f))
  BoxWithConstraints(Modifier.fillMaxWidth().weight(2.7f),contentAlignment=Alignment.Center){
   val picked=selected
   Canvas(Modifier.fillMaxSize().pointerInput(Unit){
    awaitEachGesture{
     val down=awaitFirstDown()
     val radius=min(size.width,size.height)*.09f
     fun hit(p:Offset)=points.indices.firstOrNull{(Offset(size.width*points[it].first,size.height*points[it].second)-p).getDistance()<radius*1.3f}
     val path=mutableListOf<Int>();hit(down.position)?.let{path.add(it)}
     selected=path.toList()
     while(true){
      val e=awaitPointerEvent();val ch=e.changes.first()
      if(ch.pressed){val idx=hit(ch.position);if(idx!=null&&idx !in path){path.add(idx);selected=path.toList()}}
      else{val word=path.joinToString(""){letters[it]};if(word in valid&&word !in answers)answers.add(word);if("مبارک" in answers)won=true;selected=emptyList();break}
     }
    }
   }){
    val center=Offset(size.width/2,size.height/2);val r=min(size.width,size.height)*.43f
    drawCircle(Color(0xFF0756A5).copy(alpha=.55f),r,center)
    drawCircle(cyan,r,center,style=Stroke(8.dp.toPx()))
    drawCircle(Color(0xFF8DF4FF).copy(alpha=.5f),r*.91f,center,style=Stroke(3.dp.toPx()))
    val cs=points.map{Offset(size.width*it.first,size.height*it.second)}
    for(i in 0 until (picked.size-1).coerceAtLeast(0))drawLine(gold,cs[picked[i]],cs[picked[i+1]],8.dp.toPx(),cap=StrokeCap.Round)
    cs.forEach{p->drawCircle(Color(0xFF8A4A00),min(size.width,size.height)*.09f,p+Offset(0f,5.dp.toPx()));drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFE66B),Color(0xFFFFA900))),min(size.width,size.height)*.085f,p);drawCircle(Color(0xFFFFF1A0),min(size.width,size.height)*.085f,p,style=Stroke(3.dp.toPx()))}
   }
   points.forEachIndexed{i,p->Box(Modifier.align(Alignment.TopStart).offset(maxWidth*p.first-24.dp,maxHeight*p.second-25.dp).size(48.dp),contentAlignment=Alignment.Center){Text(letters[i],fontSize=30.sp,color=Color(0xFF542609),fontWeight=FontWeight.Black)}}
  }
  Spacer(Modifier.height(6.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){repeat(6){i->Box(Modifier.weight(1f).height(46.dp).background(Color(0xFF092A65),RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){Text(answers.lastOrNull()?.getOrNull(i)?.toString()?: "",color=Color.White,fontSize=21.sp,fontWeight=FontWeight.Bold)}}}
  Spacer(Modifier.weight(.2f))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
   GameButton("💡 راهنما\n۱۰ سکه",Color(0xFF078DEB),{if(coins>=10){setCoins(coins-10);answers.add("بار")}},Modifier.weight(1f).height(74.dp),font=15)
   GameButton("↻ پاک کردن",Color(0xFF48C927),{answers.clear();won=false},Modifier.weight(1f).height(74.dp),font=18)
  }
  if(won){Spacer(Modifier.height(8.dp));GameButton("🎉 مرحله بعد",Color(0xFFFFB900),next,Modifier.fillMaxWidth().height(52.dp),true)}
 }
}

@Composable private fun Info(title:String,body:String,back:()->Unit){
 Column(Modifier.fillMaxSize().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Panel{Text(title,Modifier.padding(16.dp),color=gold,fontSize=28.sp,fontWeight=FontWeight.Bold)}
  Spacer(Modifier.height(18.dp));Panel{Text(body,Modifier.padding(20.dp),color=Color.White,textAlign=TextAlign.Center,fontSize=18.sp)}
  Spacer(Modifier.height(22.dp));GameButton("بازگشت",Color(0xFF078DEB),back,Modifier.fillMaxWidth().height(58.dp))
 }
}
@Composable private fun Panel(content: @Composable () -> Unit){
 Box(Modifier.background(Brush.verticalGradient(listOf(Color(0xFF284D8D),Color(0xFF102B61))),RoundedCornerShape(17.dp)).padding(2.dp).background(Color(0xFF15366D),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){content()}
}
@Composable private fun GameButton(label:String,color:Color,click:()->Unit,modifier:Modifier=Modifier,dark:Boolean=false,font:Int=20){
 val shape=RoundedCornerShape(20.dp)
 Box(
  modifier=modifier
   .shadow(9.dp,shape,clip=false)
   .clip(shape)
   .background(Brush.verticalGradient(listOf(Color(0xFFFFE1A0),Color(0xFFB96B2B),Color(0xFF713713))))
   .border(2.dp,Brush.verticalGradient(listOf(Color(0xFFFFF0BF),Color(0xFF6A3517))),shape)
   .clickable(onClick=click),
  contentAlignment=Alignment.Center
 ){
  Canvas(Modifier.fillMaxSize()){
   val w=size.width;val h=size.height
   drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9B5423),Color(0xFF713712),Color(0xFF4C260F))),topLeft=Offset(3.dp.toPx(),3.dp.toPx()),size=androidx.compose.ui.geometry.Size(w-6.dp.toPx(),h-6.dp.toPx()),cornerRadius=androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()))
   for(i in 0..3){
    val y=h*(.22f+i*.18f)
    drawLine(Color(0xFFFFD18A).copy(alpha=.12f),Offset(w*.08f,y),Offset(w*.92f,y-2.dp.toPx()),1.dp.toPx())
   }
   drawRoundRect(Color(0xFFFFE9B5).copy(alpha=.42f),topLeft=Offset(7.dp.toPx(),6.dp.toPx()),size=androidx.compose.ui.geometry.Size(w-14.dp.toPx(),h*.12f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(9.dp.toPx()))
   val nail=Color(0xFF4A260F)
   listOf(Offset(10.dp.toPx(),10.dp.toPx()),Offset(w-10.dp.toPx(),10.dp.toPx()),Offset(10.dp.toPx(),h-10.dp.toPx()),Offset(w-10.dp.toPx(),h-10.dp.toPx())).forEach{
    drawCircle(nail,2.5.dp.toPx(),it)
    drawCircle(Color(0xFFFFD99A),1.dp.toPx(),it-Offset(.7.dp.toPx(),.7.dp.toPx()))
   }
   drawRoundRect(Color(0xFFFFE9B5).copy(alpha=.55f),topLeft=Offset(4.dp.toPx(),4.dp.toPx()),size=androidx.compose.ui.geometry.Size(w-8.dp.toPx(),h-8.dp.toPx()),cornerRadius=androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),style=Stroke(1.dp.toPx()))
  }
  Text(label,Modifier.padding(horizontal=9.dp,vertical=7.dp),color=Color(0xFFFFF4D9),textAlign=TextAlign.Center,fontWeight=FontWeight.Black,fontSize=font.sp,lineHeight=(font+4).sp)
 }
}
