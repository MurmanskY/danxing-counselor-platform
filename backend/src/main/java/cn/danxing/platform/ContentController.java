package cn.danxing.platform;
import cn.danxing.platform.mapper.SourceRecordMapper;
import cn.danxing.platform.model.SourceRecord;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

/** 系统管理员内容维护接口：荣誉殿堂（honor/collective）、资源中心（outcome/studio）、发展日历事项。 */
@RestController
@RequestMapping("/api/content")
public class ContentController {
    private final SourceRecordMapper records;
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final CatalogService catalog;
    private static final Set<String> KINDS=Set.of("honor","collective","outcome","studio");
    private static final Map<String,String> PREFIX=Map.of("honor","H","collective","C","outcome","A","studio","S");
    private static final Set<String> LEVELS=Set.of("校级","市级","市级以上");

    public ContentController(SourceRecordMapper r,JdbcTemplate j,AuditService a,CatalogService c){records=r;jdbc=j;audit=a;catalog=c;}

    public record RecordInput(String kind,String title,String domain,String department,Map<String,Object> payload){}
    public record EventInput(String title,LocalDate eventDate,String category){}

    @GetMapping("/records") public List<SourceRecord> list(@RequestParam String kind){
        requireKind(kind);
        return records.selectList(new QueryWrapper<SourceRecord>().eq("kind",kind).orderByDesc("id"));
    }

    @PostMapping("/records") @Transactional public SourceRecord create(@RequestBody RecordInput in){
        requireKind(in.kind());
        validate(in);
        SourceRecord r=new SourceRecord();
        r.id=nextId(in.kind());
        r.kind=in.kind();
        r.title=in.title().trim();
        r.domain=Objects.toString(in.domain(),"").trim();
        r.department=Objects.toString(in.department(),"").trim();
        r.source="系统管理员维护";
        r.payload=in.payload()==null?new LinkedHashMap<>():new LinkedHashMap<>(in.payload());
        normalizePayload(r);
        records.insert(r);
        catalog.evict();
        audit.write("新增内容",r.id,r.kind+" / "+r.title);
        return r;
    }

    @PutMapping("/records/{id}") @Transactional public SourceRecord update(@PathVariable String id,@RequestBody RecordInput in){
        SourceRecord r=records.selectById(id);
        if(r==null||!KINDS.contains(r.kind))throw ApiException.missing();
        in=new RecordInput(r.kind,in.title(),in.domain(),in.department(),in.payload());
        validate(in);
        r.title=in.title().trim();
        r.domain=Objects.toString(in.domain(),"").trim();
        r.department=Objects.toString(in.department(),"").trim();
        r.payload=in.payload()==null?new LinkedHashMap<>():new LinkedHashMap<>(in.payload());
        normalizePayload(r);
        records.updateById(r);
        catalog.evict();
        audit.write("更新内容",r.id,r.kind+" / "+r.title);
        return r;
    }

    @DeleteMapping("/records/{id}") @Transactional public Map<String,Object> delete(@PathVariable String id,@RequestParam(defaultValue="false") boolean force){
        SourceRecord r=records.selectById(id);
        if(r==null||!KINDS.contains(r.kind))throw ApiException.missing();
        if(!force&&(r.kind.equals("honor")||r.kind.equals("collective"))){
            String padded=r.id.substring(0,1)+String.format("%04d",Integer.parseInt(r.id.substring(1)));
            List<String> refs=jdbc.query(
                "SELECT title FROM source_records WHERE kind='person' AND (payload->>'历史关联荣誉ID' LIKE ? OR payload->>'历史关联荣誉ID' LIKE ?)",
                (rs,rowNum)->rs.getString(1),"%"+r.id+"%","%"+padded+"%");
            if(!refs.isEmpty())return Map.of("conflict",true,"references",refs);
        }
        records.deleteById(id);
        catalog.evict();
        audit.write("删除内容",r.id,r.kind+" / "+r.title);
        return Map.of("deleted",true);
    }

    @GetMapping("/calendar-events") public List<Map<String,Object>> events(){
        return jdbc.queryForList("SELECT id,title,event_date AS \"eventDate\",category FROM development_calendar_events ORDER BY event_date");
    }

    @PostMapping("/calendar-events") @Transactional public Map<String,Object> createEvent(@RequestBody EventInput in){
        validateEvent(in);
        String id=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO development_calendar_events(id,title,event_date,category) VALUES (?,?,?,?)",id,in.title().trim(),in.eventDate(),in.category().trim());
        catalog.evict();
        audit.write("新增日历事项",id,in.title());
        return Map.of("id",id);
    }

    @PutMapping("/calendar-events/{id}") @Transactional public void updateEvent(@PathVariable String id,@RequestBody EventInput in){
        validateEvent(in);
        int n=jdbc.update("UPDATE development_calendar_events SET title=?,event_date=?,category=? WHERE id=?",in.title().trim(),in.eventDate(),in.category().trim(),id);
        if(n==0)throw ApiException.missing();
        audit.write("更新日历事项",id,in.title());
    }

    @DeleteMapping("/calendar-events/{id}") @Transactional public void deleteEvent(@PathVariable String id){
        int n=jdbc.update("DELETE FROM development_calendar_events WHERE id=?",id);
        if(n==0)throw ApiException.missing();
        audit.write("删除日历事项",id,"");
    }

    private void requireKind(String kind){if(!KINDS.contains(kind))throw ApiException.bad("不支持的内容类型");}

    private void validate(RecordInput in){
        if(in.title()==null||in.title().isBlank())throw ApiException.bad("名称不能为空");
        Map<String,Object> p=in.payload()==null?Map.of():in.payload();
        if(in.kind().equals("honor")||in.kind().equals("collective")){
            Object level=p.get("奖励级别");
            if(level==null||!LEVELS.contains(level.toString()))throw ApiException.bad("奖励级别须为：校级 / 市级 / 市级以上");
            if(in.kind().equals("honor")&&Objects.toString(p.get("姓名"),"").isBlank())throw ApiException.bad("个人荣誉需填写获奖人姓名");
        }
    }

    private void normalizePayload(SourceRecord r){
        Map<String,Object> p=r.payload;
        if(r.kind.equals("honor")||r.kind.equals("collective")){
            p.put("奖励名称",r.title);
            p.putIfAbsent("荣誉对象",r.kind.equals("honor")?"个人":"集体");
            p.putIfAbsent("公开状态","公开");
            p.putIfAbsent("是否纳入平台","是");
            p.putIfAbsent("数据匹配状态","已填充");
        }
        if(r.kind.equals("studio"))p.put("工作室名称",r.title);
    }

    private void validateEvent(EventInput in){
        if(in.title()==null||in.title().isBlank())throw ApiException.bad("事项名称不能为空");
        if(in.eventDate()==null)throw ApiException.bad("请选择事项日期");
        if(in.category()==null||in.category().isBlank())throw ApiException.bad("主办方不能为空");
    }

    private String nextId(String kind){
        String prefix=PREFIX.get(kind);
        String max=jdbc.queryForObject("SELECT max(id) FROM source_records WHERE kind=?",String.class,kind);
        int n=0;
        if(max!=null&&max.startsWith(prefix))n=Integer.parseInt(max.substring(prefix.length()));
        return prefix+String.format("%03d",n+1);
    }
}
