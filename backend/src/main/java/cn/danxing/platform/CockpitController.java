package cn.danxing.platform;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/** 数据驾驶舱：学生与辅导员队伍的统计分析及明细分页查询（仅管理员辅导员可见）。 */
@RestController
@RequestMapping("/api/cockpit")
public class CockpitController {
    private final JdbcTemplate jdbc;
    public CockpitController(JdbcTemplate j){jdbc=j;}

    @GetMapping("/summary") public Map<String,Object> summary(){
        Map<String,Object> out=new LinkedHashMap<>();
        int students=one("SELECT count(*) FROM cockpit_students");
        int full=one("SELECT count(*) FROM cockpit_counselors WHERE c_type='专职辅导员'");
        int talent=one("SELECT count(*) FROM cockpit_counselors WHERE c_type='人才工程兼职辅导员'");
        int other=one("SELECT count(*) FROM cockpit_counselors WHERE c_type NOT IN ('专职辅导员','人才工程兼职辅导员')");
        int counselors=full+talent+other;
        int fte=full+talent;
        out.put("students",students);
        out.put("counselors",counselors);
        out.put("fullTime",full);
        out.put("talent",talent);
        out.put("otherPartTime",other);
        out.put("fte",fte);
        out.put("ratio",fte>0?Math.round(students*10.0/fte)/10.0:null);
        out.put("byLevel",groupCount("SELECT level k,count(*) v FROM cockpit_students GROUP BY level"));
        out.put("byGrade",groupCount("SELECT grade k,count(*) v FROM cockpit_students GROUP BY grade"));
        out.put("byCategory",groupCount("SELECT category k,count(*) v FROM cockpit_students GROUP BY category"));
        out.put("byGender",groupCount("SELECT gender k,count(*) v FROM cockpit_students GROUP BY gender"));
        out.put("byRegion",groupCount("SELECT region k,count(*) v FROM cockpit_students GROUP BY region"));
        out.put("counselorTypes",groupCount("SELECT c_type k,count(*) v FROM cockpit_counselors GROUP BY c_type"));
        out.put("classTypes",groupCount("SELECT class_type k,count(*) v FROM cockpit_counselors GROUP BY class_type"));
        out.put("topStudentDepts",jdbc.queryForList("""
            SELECT dept, count(*) students,
              count(*) FILTER (WHERE level='本科生') ben,
              count(*) FILTER (WHERE level='硕士生') shuo,
              count(*) FILTER (WHERE level='博士生') bo
            FROM cockpit_students GROUP BY dept ORDER BY students DESC LIMIT 12"""));
        out.put("topCounselorUnits",jdbc.queryForList("SELECT unit,count(*) total FROM cockpit_counselors GROUP BY unit ORDER BY total DESC LIMIT 20"));
        out.put("cross",jdbc.queryForList("SELECT c_type,class_type,count(*) total FROM cockpit_counselors GROUP BY c_type,class_type ORDER BY c_type,class_type"));
        out.put("deptTable",deptTable());
        out.put("history",jdbc.queryForList("SELECT scope,saved_at AS \"savedAt\",payload FROM cockpit_history ORDER BY saved_at"));
        return out;
    }

    @GetMapping("/depts") public List<Map<String,Object>> deptTable(){
        List<Map<String,Object>> students=jdbc.queryForList("""
            SELECT dept, count(*) students,
              count(*) FILTER (WHERE level='本科生') ben,
              count(*) FILTER (WHERE level='硕士生') shuo,
              count(*) FILTER (WHERE level='博士生') bo
            FROM cockpit_students GROUP BY dept""");
        Map<String,Map<String,Object>> byUnit=new HashMap<>();
        for(Map<String,Object> row:jdbc.queryForList("""
            SELECT unit,
              count(*) FILTER (WHERE c_type='专职辅导员') full,
              count(*) FILTER (WHERE c_type='人才工程兼职辅导员') talent,
              count(*) FILTER (WHERE c_type NOT IN ('专职辅导员','人才工程兼职辅导员')) other
            FROM cockpit_counselors GROUP BY unit""")) byUnit.put((String)row.get("unit"),row);
        for(Map<String,Object> row:students){
            Map<String,Object> c=byUnit.get(row.get("dept"));
            long full=c==null?0:((Number)c.get("full")).longValue();
            long talent=c==null?0:((Number)c.get("talent")).longValue();
            long other=c==null?0:((Number)c.get("other")).longValue();
            long studentCount=((Number)row.get("students")).longValue();
            long fte=full+talent;
            row.put("full",full);row.put("talent",talent);row.put("other",other);
            row.put("fte",fte);
            row.put("ratio",fte>0?Math.round(studentCount*10.0/fte)/10.0:null);
            row.put("qualified",fte>0&&studentCount<=200.0*fte);
        }
        students.sort((a,b)->{
            Double ra=a.get("ratio")==null?-1.0:((Number)a.get("ratio")).doubleValue();
            Double rb=b.get("ratio")==null?-1.0:((Number)b.get("ratio")).doubleValue();
            return Double.compare(rb,ra);
        });
        return students;
    }

    @GetMapping("/students") public Map<String,Object> students(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size){
        return detail("cockpit_students",List.of("sid","name","dept","major"),query,page,size);
    }

    @GetMapping("/counselors") public Map<String,Object> counselors(@RequestParam(defaultValue="") String query,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size){
        return detail("cockpit_counselors",List.of("name","eid","unit"),query,page,size);
    }

    private Map<String,Object> detail(String table,List<String> columns,String query,int page,int size){
        String q="%"+query.trim()+"%";
        String where="(sid ILIKE ? OR name ILIKE ? OR dept ILIKE ? OR major ILIKE ?)";
        if(table.equals("cockpit_counselors"))where="(name ILIKE ? OR eid ILIKE ? OR unit ILIKE ? OR unit ILIKE ?)";
        int total=one("SELECT count(*) FROM "+table+" WHERE "+where,q,q,q,q);
        int p=Math.max(1,page),s=Math.min(100,Math.max(1,size));
        List<Map<String,Object>> rows=jdbc.queryForList("SELECT * FROM "+table+" WHERE "+where+" ORDER BY 1 LIMIT ? OFFSET ?",q,q,q,q,s,(p-1)*s);
        return Map.of("records",rows,"total",total,"page",p,"size",s);
    }

    private Map<String,Long> groupCount(String sql){
        Map<String,Long> out=new LinkedHashMap<>();
        jdbc.query(sql,(rs)->{String k=rs.getString("k");out.put(k==null||k.isBlank()?"未填写":k,rs.getLong("v"));});
        return out;
    }

    private int one(String sql,Object...args){Integer n=jdbc.queryForObject(sql,Integer.class,args);return n==null?0:n;}
}
