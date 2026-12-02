package com.dylan.musicplayer

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import android.graphics.Color
import android.net.Uri

class MainActivity : Activity() {
 private var player:MediaPlayer?=null
 private var eq:Equalizer?=null
 private val songs=mutableListOf<Song>()
 private var current=-1
 private lateinit var list:LinearLayout
 private lateinit var now:TextView
 private lateinit var speedLabel:TextView
 data class Song(val title:String,val artist:String,val uri:Uri)
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=Color.rgb(16,18,27);window.navigationBarColor=Color.rgb(16,18,27)
 val permission=if(Build.VERSION.SDK_INT>=33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
 if(checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(permission),10) else showUi()}
 override fun onRequestPermissionsResult(r:Int,p:Array<out String>,g:IntArray){super.onRequestPermissionsResult(r,p,g);if(r==10&&g.isNotEmpty()&&g[0]==PackageManager.PERMISSION_GRANTED)showUi() else Toast.makeText(this,"Permite el acceso a tu música.",Toast.LENGTH_LONG).show()}
 private fun showUi(){
 val root=LinearLayout(this).apply{orientation=1;setPadding(18,16,18,10);setBackgroundColor(Color.rgb(16,18,27))}
 fun label(s:String,z:Float=16f)=TextView(this).apply{text=s;textSize=z;setTextColor(Color.WHITE);setPadding(4,7,4,7)}
 root.addView(label("RITMO • MUSIC",25f));root.addView(label("Tu música, a tu manera",14f))
 val search=EditText(this).apply{hint="Buscar canción o artista";setTextColor(-1);setHintTextColor(0xffaab0c0.toInt())};root.addView(search)
 now=label("Selecciona una canción",17f);root.addView(now)
 val controls=LinearLayout(this).apply{gravity=Gravity.CENTER}
 listOf("⏮","▶ / ❚❚","⏭").forEachIndexed{i,t->controls.addView(Button(this).apply{text=t;setOnClickListener{when(i){0->playAt((current-1).coerceAtLeast(0));1->if(player?.isPlaying==true)player?.pause() else player?.start();2->playAt((current+1).coerceAtMost(songs.lastIndex))}}})};root.addView(controls)
 root.addView(label("Velocidad",15f));speedLabel=label("1.00×");root.addView(speedLabel)
 root.addView(SeekBar(this).apply{max=15;progress=5;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(b:SeekBar?,p:Int,u:Boolean){val rate=.5f+p*.1f;speedLabel.text=String.format("%.2f×",rate);if(Build.VERSION.SDK_INT>=23)try{player?.playbackParams=player?.playbackParams?.setSpeed(rate)}catch(_:Exception){}};override fun onStartTrackingTouch(b:SeekBar?){};override fun onStopTrackingTouch(b:SeekBar?){}}})
 root.addView(Button(this).apply{text="Ecualizador";setOnClickListener{showEqualizer()}});root.addView(label("BIBLIOTECA",17f))
 val scroll=ScrollView(this);list=LinearLayout(this).apply{orientation=1};scroll.addView(list);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);loadSongs()
 search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render(s?.toString().orEmpty())};override fun afterTextChanged(s:android.text.Editable?){}})
 }
 private fun loadSongs(){songs.clear();val collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;val projection=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST)
 contentResolver.query(collection,projection,"is_music != 0",null,"title ASC")?.use{c->val id=c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);val title=c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);val artist=c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);while(c.moveToNext())songs.add(Song(c.getString(title)?:"Sin título",c.getString(artist)?:"Artista desconocido",Uri.withAppendedPath(collection,c.getLong(id).toString())))}
 render("")}
 private fun render(filter:String){if(!::list.isInitialized)return;list.removeAllViews();val found=songs.indices.filter{songs[it].title.contains(filter,true)||songs[it].artist.contains(filter,true)}
 if(found.isEmpty())list.addView(TextView(this).apply{text="No se encontraron canciones";setTextColor(-1);setPadding(8,20,8,20)})
 found.forEach{i->list.addView(TextView(this).apply{text="♫  "+songs[i].title+"\n     "+songs[i].artist;textSize=16f;setTextColor(-1);setPadding(12,14,8,14);setOnClickListener{playAt(i)}})}}
 private fun playAt(index:Int){if(index !in songs.indices)return;try{player?.release();eq?.release();current=index;player=MediaPlayer().apply{setAudioStreamType(AudioManager.STREAM_MUSIC);setDataSource(this@MainActivity,songs[index].uri);setOnPreparedListener{it.start();now.text="▶  "+songs[index].title+" — "+songs[index].artist;eq=try{Equalizer(0,it.audioSessionId).apply{enabled=true}}catch(_:Exception){null}};setOnCompletionListener{if(current<songs.lastIndex)playAt(current+1)};prepareAsync()}}catch(e:Exception){Toast.makeText(this,"No se pudo reproducir el archivo",Toast.LENGTH_SHORT).show()}}
 private fun showEqualizer(){val bands=eq?.numberOfBands?.toInt()?:0;if(bands==0){Toast.makeText(this,"Ecualizador no disponible para esta sesión.",Toast.LENGTH_LONG).show();return}
 val panel=LinearLayout(this).apply{orientation=1;setPadding(24,12,24,12)};val dialog=android.app.AlertDialog.Builder(this).setTitle("Ecualizador").setView(panel).setPositiveButton("Listo",null).create()
 for(i in 0 until bands){panel.addView(TextView(this).apply{text="Banda "+(i+1);setTextColor(Color.BLACK)});val range=eq!!.getBandLevelRange();panel.addView(SeekBar(this).apply{max=(range[1]-range[0]).toInt();progress=(eq!!.getBandLevel(i.toShort())-range[0]).toInt();setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(b:SeekBar?,p:Int,u:Boolean){if(u)try{eq?.setBandLevel(i.toShort(),(p+range[0]).toShort())}catch(_:Exception){}};override fun onStartTrackingTouch(b:SeekBar?){};override fun onStopTrackingTouch(b:SeekBar?){}})})};dialog.show()}
 override fun onDestroy(){player?.release();eq?.release();super.onDestroy()}
}