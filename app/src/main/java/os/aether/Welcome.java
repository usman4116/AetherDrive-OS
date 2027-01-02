package os.aether;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Brand is a per-driver choice. Power/wake events are not proof of ignition. */
final class Welcome {
  static final String[] MAKES = {
    "Toyota","Suzuki","Honda","Daihatsu","Haval","MG","Kia","Hyundai","Changan","BYD",
    "Jetour","Tator","Chery","GWM","ORA","Tank","BAIC","DFSK","Deepal","Dongfeng","FAW",
    "Foton","GAC","Geely","JAC","Jaecoo","Omoda","Seres","Sokon","Wuling","XPeng","Zotye",
    "Audi","BMW","Chevrolet","Fiat","Ford","Isuzu","Jaguar","Jeep",
    "Land Rover","Lexus","Mazda","Mercedes-Benz","Mitsubishi","Nissan","Peugeot","Porsche",
    "Proton","Renault","Škoda","Subaru","Tata","Tesla","Volkswagen","Volvo","United","Prince",
    "Regal","Crown","Honri","Karry","Other · type a name"
  };
  static void choose(Dash d, boolean initial) {
    if(!d.allowed()) return;
    AlertDialog picker = new AlertDialog.Builder(d).setTitle("Choose your car brand")
        .setItems(MAKES,(dialog,i)->{
          if(!d.allowed())return;
          if(i==MAKES.length-1)d.input("Car brand",name->save(d,name,initial));
          else save(d,MAKES[i],initial);
        }).setNegativeButton("Later",(dialog,i)->{if(initial)d.beginSetup();}).create();
    picker.setOnCancelListener(dialog->{if(initial)d.beginSetup();});
    d.modal=picker;
    picker.show();
  }
  static void save(Dash d,String name,boolean initial) {
    if(!d.allowed())return;
    d.p.edit().putString("brand",name).apply();
    if(!initial && d.page==3)d.page(3);
    show(d,initial);
  }
  static void show(Dash d,boolean initial) {
    String make=d.p.getString("brand","");
    if(make.isEmpty()||!d.allowed()||d.isFinishing()||d.isDestroyed())return;
    Dialog screen=new Dialog(d,android.R.style.Theme_Material_NoActionBar_Fullscreen);
    d.intro=screen;
    LinearLayout layout=d.box(true);
    layout.setGravity(Gravity.CENTER);
    GradientDrawable sky=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        new int[]{0xff11263f,0xff060e1e,0xff030711});
    layout.setBackground(sky);
    TextView heading=d.txt("AETHERDRIVE",12);
    heading.setLetterSpacing(.34f);heading.setTextColor(0xff8bd8ff);
    d.add(layout,heading,-1,d.dp(42),0);
    String key=make.equals("Mercedes-Benz")?"mercedes":make.equals("Škoda")?"skoda":
        make.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
    int id=d.getResources().getIdentifier("brand_"+key,"drawable",d.getPackageName());
    int height=Math.min(d.dp(146),d.getResources().getDisplayMetrics().heightPixels/3);
    if(id!=0){
      ImageView badge=new ImageView(d);
      badge.setImageResource(id);badge.setContentDescription(make+" logo");
      badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
      d.add(layout,badge,Math.min(d.dp(244),d.getResources().getDisplayMetrics().widthPixels-d.dp(32)),height,0);
    }else{
      TextView word=d.txt(make.toUpperCase(Locale.ROOT),36);
      word.setTextColor(Color.WHITE);word.setTypeface(Typeface.create("sans-serif-black",0));
      word.setLetterSpacing(.10f);word.setAutoSizeTextTypeUniformWithConfiguration(10,38,1,2);
      d.add(layout,word,-1,height,0);
    }
    TextView title=d.txt("Welcome to "+make+" Airlines",24);
    title.setAutoSizeTextTypeUniformWithConfiguration(11,26,1,2);
    title.setTextColor(Color.WHITE);
    d.add(layout,title,-1,d.dp(64),0);
    TextView skip=d.txt("Tap to continue",13);skip.setTextColor(0xff93aec8);
    d.add(layout,skip,-1,d.dp(42),0);
    screen.setContentView(layout);
    layout.setOnClickListener(v->screen.dismiss());
    screen.setOnDismissListener(dialog->{
      if(d.intro!=screen)return;
      d.intro=null;
      if(initial && !d.isDestroyed() && !d.isFinishing() && d.allowed())d.beginSetup();
    });
    screen.show();
    d.h.postDelayed(()->{if(screen.isShowing())screen.dismiss();},3000);
  }
}
