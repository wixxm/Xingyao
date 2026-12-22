package cn.wikjx.xingyao;

import java.util.*;
import org.json.*;
import static cn.wikjx.xingyao.Token.check;

/** Account groups use stable IDs in the encrypted database. The two filters are virtual. */
final class Groups {
    static final String ALL="", STAR="*";
    static final String WORK="79020d4d-7ac5-454a-b25c-d61ec9dbbc77", PERSONAL="99bb432c-ea68-44d6-ab7f-9085ca2a5790";
    final LinkedHashMap<String,String> names=new LinkedHashMap<>();
    Groups(){names.put(WORK,"工作");names.put(PERSONAL,"个人");}
    Groups(Groups other){names.putAll(other.names);}
    static boolean fixed(String id){return WORK.equals(id)||PERSONAL.equals(id);}
    static boolean matches(Token t,String id){return ALL.equals(id)||(STAR.equals(id)?t.favorite:t.groups.contains(id));}
    String find(String name){
        for(Map.Entry<String,String> entry:names.entrySet())if(entry.getValue().equalsIgnoreCase(name))return entry.getKey();
        return null;
    }
    String save(String id,String raw){
        String name=Token.label(raw);
        if(name.isEmpty()||name.codePointCount(0,name.length())>24)throw new IllegalArgumentException("请输入 1 到 24 个字符的分组名称");
        String existing=find(name);
        if(name.equals("全部")||name.equals("常用")||existing!=null&&!existing.equals(id))throw new IllegalArgumentException("这个分组名称已存在");
        if(id==null){
            if(names.size()>=128)throw new IllegalArgumentException("分组数量已达上限");
            id=UUID.randomUUID().toString();
        }else check(names.containsKey(id)&&!fixed(id));
        names.put(id,name);return id;
    }
    JSONArray json() throws Exception {
        JSONArray result=new JSONArray();
        for(Map.Entry<String,String> e:names.entrySet())result.put(new JSONObject().put("uuid",e.getKey()).put("name",e.getValue()));
        return result;
    }
    static Groups read(JSONArray array) throws Exception {
        Groups result=new Groups();
        if(array==null)return result;
        check(array.length()<=128);
        for(int i=0;i<array.length();i++){
            JSONObject entry=array.getJSONObject(i);
            String id=UUID.fromString(entry.getString("uuid")).toString(),name=Token.label(entry.getString("name"));
            if(fixed(id))continue;
            check(!result.names.containsKey(id)&&result.names.size()<128&&!name.isEmpty()&&name.length()<=256);
            result.names.put(id,name);
        }
        return result;
    }
    // Import only memberships of new accounts. Preserve local names after a rename.
    Token merge(Token t,Groups source){
        Set<String> mapped=new LinkedHashSet<>();
        for(String id:t.groups){
            String name=source.names.get(id);if(name==null)continue;
            String target=names.containsKey(id)?id:find(name);
            if(target==null){check(names.size()<128);names.put(id,name);target=id;}
            mapped.add(target);
        }
        return t.classified(t.favorite,mapped);
    }
}
