package cn.wikjx.xingyao;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Selection is session-only. No account or group names are put in UI preferences. */
final class GroupPanel {
    final Main a;
    String selected=Groups.ALL;
    GroupPanel(Main a){this.a=a;}

    void bar(){
        LinearLayout line=a.column(a.header,5,false);line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        HorizontalScrollView strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
        line.addView(strip,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout tabs=new LinearLayout(a);strip.addView(tabs);
        LinkedHashMap<String,String> filters=new LinkedHashMap<>();
        filters.put(Groups.ALL,"全部");filters.put(Groups.STAR,"常用");filters.putAll(a.vault.groups.names);
        if(!filters.containsKey(selected))selected=Groups.ALL;
        for(Map.Entry<String,String> e:filters.entrySet()){
            String id=e.getKey();TextView tab=new TextView(a);
            tab.setText(e.getValue());tab.setTextSize(14);tab.setGravity(Gravity.CENTER);tab.setSingleLine();
            tab.setMinWidth(a.dp(58));tab.setMinHeight(a.dp(44));tab.setPadding(a.dp(13),0,a.dp(13),0);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.rightMargin=a.dp(3);tabs.addView(tab,lp);
            tab.setTag(id);paint(tab);
            a.action(tab,e.getValue(),()->{
                if(!a.home||a.overlay!=null||a.searchBox==null)return;
                selected=id;
                for(int i=0;i<tabs.getChildCount();i++)paint((TextView)tabs.getChildAt(i));
                reveal(strip,tab);a.filterRows(a.searchBox.getText().toString());
            });
            if(tab.isSelected())tab.post(()->reveal(strip,tab));
        }
        TextView manage=new TextView(a);manage.setText("管理");manage.setTextSize(14);manage.setTextColor(a.blue);
        manage.setGravity(Gravity.CENTER);manage.setMinWidth(a.dp(50));manage.setMinHeight(a.dp(44));line.addView(manage);
        manage.setTooltipText("管理分组");a.action(manage,"管理分组",this::manage);
    }
    private void reveal(HorizontalScrollView strip,View tab){
        int x=strip.getScrollX();
        if(tab.getLeft()<x)strip.scrollTo(tab.getLeft(),0);
        else if(tab.getRight()>x+strip.getWidth())strip.scrollTo(tab.getRight()-strip.getWidth(),0);
    }
    private void paint(TextView tab){
        boolean on=selected.equals(tab.getTag());tab.setSelected(on);tab.setTextColor(on?a.blue:a.MUTED);
        tab.setTypeface(Typeface.create(on?"sans-serif-medium":"sans-serif",0));
        tab.setBackground(new android.graphics.drawable.InsetDrawable(a.bg(on?Studio.alpha(a.blue,a.dark?42:26):0,17),0,a.dp(5),0,a.dp(5)));
    }
    private CheckBox check(LinearLayout box,String title,boolean on){
        CheckBox field=new CheckBox(a);field.setText(title);field.setTextColor(a.WHITE);field.setTextSize(16);
        field.setSaveEnabled(false);field.setChecked(on);field.setMinHeight(a.dp(45));field.setFilterTouchesWhenObscured(true);
        field.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{a.blue,a.MUTED}));
        return a.add(box,field,0);
    }
    void details(Token token){
        a.style.group("账号分组 · 可多选");
        LinearLayout box=a.style.card();box.setPadding(a.dp(12),a.dp(5),a.dp(12),a.dp(5));
        CheckBox star=check(box,"常用",token.favorite);
        Map<String,CheckBox> entries=new LinkedHashMap<>();
        for(Map.Entry<String,String> group:a.vault.groups.names.entrySet()){
            String id=group.getKey();entries.put(id,check(box,group.getValue(),token.groups.contains(id)));
        }
        TextView add=a.text(box,"＋ 新建分组",15,a.blue,0);add.setMinHeight(a.dp(45));add.setGravity(Gravity.CENTER_VERTICAL);
        EditText name=a.field("新分组名称",false);name.setVisibility(View.GONE);
        a.action(add,"新建分组",()->{name.setVisibility(View.VISIBLE);add.setVisibility(View.GONE);name.requestFocus();});
        a.feedback();
        TextView done=a.button(a.page,"返回验证码",true,()->{
            Set<String> ids=new LinkedHashSet<>();
            for(Map.Entry<String,CheckBox> entry:entries.entrySet())if(entry.getValue().isChecked())ids.add(entry.getKey());
            Groups catalog=new Groups(a.vault.groups);
            String input=name.getText().toString();
            if(!input.trim().isEmpty()){
                try{ids.add(catalog.save(null,input));}catch(IllegalArgumentException e){a.message(e.getMessage());return;}
            }
            if(star.isChecked()!=token.favorite||!ids.equals(token.groups)){
                ArrayList<Token> next=new ArrayList<>(a.vault.items);int at=next.indexOf(token);if(at<0)return;
                next.set(at,token.classified(star.isChecked(),ids));
                if(!a.commit(next,catalog))return;
            }
            a.returnHome();
        });
        CompoundButton.OnCheckedChangeListener changed=(v,on)->done.setText("保存并返回");
        star.setOnCheckedChangeListener(changed);
        for(CheckBox field:entries.values())field.setOnCheckedChangeListener(changed);
        name.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){done.setText("保存并返回");}
            public void afterTextChanged(android.text.Editable s){}
        });
    }
    void manage(){
        a.begin("管理分组","长按首页账号可勾选常用和多个分组。工作和个人为内置分组。" );
        a.button(a.page,"＋ 新建分组",true,()->edit(null));
        LinearLayout box=a.style.card();
        for(Map.Entry<String,String> group:a.vault.groups.names.entrySet()){
            String id=group.getKey();int count=0;
            for(Token t:a.vault.items)if(t.groups.contains(id))count++;
            if(Groups.fixed(id)){
                TextView label=a.text(box,group.getValue()+"  ·  "+count+" 项",15,a.MUTED,0);
                label.setGravity(Gravity.CENTER_VERTICAL);label.setMinHeight(a.dp(45));
            }else a.style.link(box,group.getValue(),count+" 项",()->edit(id));
        }
        a.button(a.page,"返回验证码",false,a::returnHome);
    }
    private void edit(String id){
        boolean create=id==null;String original=a.vault.groups.names.get(id);
        a.begin(create?"新建分组":"编辑分组","分组名称最多 24 个字符。分组和账号一起加密备份。");a.panelBack=this::manage;
        EditText input=a.field("分组名称",false);if(!create){input.setText(original);input.setSelection(input.length());}
        a.feedback();a.button(a.page,create?"创建分组":"保存名称",true,()->{
            Groups catalog=new Groups(a.vault.groups);
            try{catalog.save(id,input.getText().toString());}catch(IllegalArgumentException e){a.message(e.getMessage());return;}
            if(a.commit(new ArrayList<>(a.vault.items),catalog))manage();
        });
        if(!create)a.button(a.page,"删除分组",false,()->{
            a.begin("删除「"+original+"」？","账号及验证码都会保留，其他分组和常用标记不受影响。");a.panelBack=()->edit(id);
            a.button(a.page,"取消",true,a.panelBack);a.feedback();
            a.button(a.page,"确认删除分组",false,()->{
                Groups catalog=new Groups(a.vault.groups);catalog.names.remove(id);
                ArrayList<Token> next=new ArrayList<>();
                for(Token t:a.vault.items){
                    Set<String> ids=new LinkedHashSet<>(t.groups);
                    next.add(ids.remove(id)?t.classified(t.favorite,ids):t);
                }
                if(a.commit(next,catalog)){if(id.equals(selected))selected=Groups.ALL;manage();}
            }).setTextColor(a.RED);
        }).setTextColor(a.RED);
        a.button(a.page,"取消",false,this::manage);
    }
}
