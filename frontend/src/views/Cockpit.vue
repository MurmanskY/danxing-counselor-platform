<template>
  <div v-if="summary" class="cockpit">
    <header class="page-heading">
      <p class="eyebrow">DATA COCKPIT</p>
      <h1>学生工作与辅导员队伍数据驾驶舱</h1>
      <p>统计范围：2026—2027 学年 · 秋季学期 ｜ 师生比口径：仅计算专职辅导员及人才工程兼职辅导员</p>
    </header>

    <div class="manager-kpis cockpit-kpis">
      <article><span class="mk-icon" style="background:#e9f2ff">👥</span><div class="mk-body"><strong>{{ fmt(summary.students) }}<small> 人</small></strong><span class="mk-label">在校学生总数</span><small class="mk-note">本科生 {{ fmt(summary.byLevel["本科生"]) }} ｜ 硕士生 {{ fmt(summary.byLevel["硕士生"]) }} ｜ 博士生 {{ fmt(summary.byLevel["博士生"]) }}</small></div></article>
      <article><span class="mk-icon" style="background:#e6f7ee">🧑‍🏫</span><div class="mk-body"><strong>{{ summary.counselors }}<small> 人</small></strong><span class="mk-label">辅导员总数</span><small class="mk-note">专职 {{ summary.fullTime }} ｜ 人才工程兼职 {{ summary.talent }} ｜ 其他兼职 {{ summary.otherPartTime }}</small></div></article>
      <article><span class="mk-icon" style="background:#fdf3e0">📊</span><div class="mk-body"><strong>{{ summary.fte }}<small> 人</small></strong><span class="mk-label">师生比计入人次</span><small class="mk-note">专职 + 人才工程兼职</small></div></article>
      <article><span class="mk-icon" style="background:#f0ebff">🎯</span><div class="mk-body"><strong>1 : {{ summary.ratio }}</strong><span class="mk-label">综合师生比</span><small class="mk-note">{{ summary.ratio <= 200 ? "优于 1:200 达标线" : "超过 1:200 达标线" }}</small></div></article>
    </div>

    <section class="panel cockpit-section">
      <div class="section-head"><div><p class="eyebrow">STUDENTS & RATIO</p><h2>学生数据及师生比情况</h2></div></div>
      <div class="cockpit-grid-2">
        <div>
          <h3 class="chart-title">各院系学生人数排行（前 12）</h3>
          <div class="distribution-list">
            <div v-for="d in summary.topStudentDepts" :key="d.dept">
              <span class="dept-name" :title="d.dept">{{ d.dept }}</span>
              <span class="distribution-track"><i :style="{ width: (d.students / summary.topStudentDepts[0].students) * 100 + '%' }"></i></span>
              <strong>{{ fmt(d.students) }}</strong>
            </div>
          </div>
        </div>
        <div>
          <h3 class="chart-title">学历层次占比</h3>
          <div class="side-donut-layout">
            <svg class="donut-chart side-donut" viewBox="0 0 144 144">
              <circle cx="72" cy="72" r="52" class="donut-track" />
              <circle v-for="seg in levelSegments" :key="seg.label" cx="72" cy="72" r="52" pathLength="100" class="donut-segment" :style="{ color: seg.color }" :stroke-dasharray="`${seg.percent} ${100 - seg.percent}`" :stroke-dashoffset="-seg.offset" />
              <text x="72" y="69" class="donut-total">{{ fmt(summary.students) }}</text>
              <text x="72" y="88" class="donut-caption">学生</text>
            </svg>
            <ul class="donut-legend side-legend">
              <li v-for="seg in levelSegments" :key="seg.label"><span class="legend-dot" :style="{ background: seg.color }"></span><span>{{ seg.label }}</span><strong>{{ fmt(seg.value) }}</strong><em>{{ Math.round(seg.percent) }}%</em></li>
            </ul>
          </div>
        </div>
      </div>
      <div class="cockpit-grid-3 structure-row">
        <div v-for="dim in structureDims" :key="dim.key">
          <h3 class="chart-title">{{ dim.label }}</h3>
          <div class="distribution-list">
            <div v-for="[k, v] in dim.rows" :key="k">
              <span class="dept-name">{{ k }}</span>
              <span class="distribution-track"><i :style="{ width: dim.width(v) + '%' }"></i></span>
              <strong>{{ fmt(v) }}</strong>
            </div>
          </div>
        </div>
      </div>
      <h3 class="chart-title">各院系辅导员配置与师生比（按师生比降序）</h3>
      <div class="table-wrap dept-table-wrap">
        <table>
          <thead><tr><th>院系</th><th>学生总数</th><th>本科生</th><th>硕士生</th><th>博士生</th><th>专职辅导员</th><th>人才工程兼职</th><th>其他兼职</th><th>计入人次</th><th>师生比</th><th>达标情况</th></tr></thead>
          <tbody>
            <tr v-for="d in pagedDepts" :key="d.dept">
              <td>{{ d.dept }}</td><td>{{ fmt(d.students) }}</td><td>{{ fmt(d.ben) }}</td><td>{{ fmt(d.shuo) }}</td><td>{{ fmt(d.bo) }}</td>
              <td>{{ d.full }}</td><td>{{ d.talent }}</td><td>{{ d.other }}</td><td>{{ d.fte }}</td>
              <td>{{ d.ratio == null ? "—" : "1 : " + d.ratio }}</td>
              <td><span class="ratio-badge" :class="d.qualified ? 'ok' : 'warn'">{{ d.qualified ? "达标" : "需关注" }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="pagination">
        <button class="page-nav" :disabled="deptPage === 1" @click="deptPage--">‹ 上一页</button>
        <span class="muted">{{ deptPage }} / {{ deptPages }}（共 {{ summary.deptTable.length }} 个院系）</span>
        <button class="page-nav" :disabled="deptPage === deptPages" @click="deptPage++">下一页 ›</button>
      </div>
    </section>

    <section class="panel cockpit-section">
      <div class="section-head"><div><p class="eyebrow">COUNSELOR TEAM</p><h2>辅导员队伍</h2></div></div>
      <div class="cockpit-grid-2">
        <div>
          <h3 class="chart-title">辅导员类别构成</h3>
          <div class="distribution-list">
            <div v-for="[k, v] in sortedEntries(summary.counselorTypes)" :key="k">
              <span class="dept-name">{{ k }}</span>
              <span class="distribution-track"><i :style="{ width: (v / summary.counselors) * 100 + '%' }"></i></span>
              <strong>{{ v }}</strong>
            </div>
          </div>
          <h3 class="chart-title" style="margin-top:18px">带班类别构成</h3>
          <div class="distribution-list">
            <div v-for="[k, v] in sortedEntries(summary.classTypes)" :key="k">
              <span class="dept-name">{{ k }}</span>
              <span class="distribution-track"><i :style="{ width: (v / summary.counselors) * 100 + '%' }"></i></span>
              <strong>{{ v }}</strong>
            </div>
          </div>
        </div>
        <div>
          <h3 class="chart-title">各单位辅导员人数（前 20 名）</h3>
          <div class="distribution-list">
            <div v-for="u in summary.topCounselorUnits" :key="u.unit">
              <span class="dept-name" :title="u.unit">{{ u.unit }}</span>
              <span class="distribution-track"><i :style="{ width: (u.total / summary.topCounselorUnits[0].total) * 100 + '%' }"></i></span>
              <strong>{{ u.total }}</strong>
            </div>
          </div>
        </div>
      </div>
      <h3 class="chart-title">辅导员类别 × 带班类别 交叉分析</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>辅导员类别</th><th v-for="c in classTypeList" :key="c">{{ c }}</th><th>合计</th></tr></thead>
          <tbody>
            <tr v-for="row in crossRows" :key="row.type">
              <td>{{ row.type }}</td>
              <td v-for="c in classTypeList" :key="c">{{ row.values[c] || 0 }}</td>
              <td><strong>{{ row.total }}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="panel cockpit-section">
      <div class="section-head"><div><p class="eyebrow">HISTORY</p><h2>历史数据</h2></div></div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>指标</th><th v-for="h in summary.history" :key="h.scope">{{ h.scope }}</th></tr></thead>
          <tbody>
            <tr v-for="row in historyRows" :key="row.label">
              <td>{{ row.label }}</td>
              <td v-for="h in summary.history" :key="h.scope">{{ row.value(h) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="panel cockpit-section">
      <div class="section-head"><div><p class="eyebrow">DETAILS</p><h2>数据明细</h2></div><span class="tag neutral">只读展示 · 数据通过导入更新</span></div>
      <div class="tabs content-tabs">
        <button :class="{ selected: detailTab === 'students' }" @click="detailTab = 'students'; detailQuery = ''; detailPage = 1; loadDetails()">学生明细</button>
        <button :class="{ selected: detailTab === 'counselors' }" @click="detailTab = 'counselors'; detailQuery = ''; detailPage = 1; loadDetails()">辅导员明细</button>
      </div>
      <div class="content-toolbar">
        <input v-model="detailQuery" type="search" placeholder="搜索学号 / 姓名 / 院系 / 专业" @input="detailPage = 1; loadDetails()" />
        <span class="muted">共 {{ detailTotal }} 条</span>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr v-if="detailTab === 'students'"><th>学号</th><th>姓名</th><th>院系</th><th>专业</th><th>层次</th><th>年级</th><th>大类</th></tr>
            <tr v-else><th>工号</th><th>姓名</th><th>性别</th><th>类别</th><th>带班类别</th><th>单位</th></tr>
          </thead>
          <tbody>
            <tr v-for="r in detailRecords" :key="r.sid || r.eid">
              <template v-if="detailTab === 'students'">
                <td>{{ r.sid }}</td><td>{{ r.name }}</td><td>{{ r.dept }}</td><td>{{ r.major }}</td><td>{{ r.level }}</td><td>{{ r.grade || "—" }}</td><td>{{ r.category || "—" }}</td>
              </template>
              <template v-else>
                <td>{{ r.eid }}</td><td>{{ r.name }}</td><td>{{ r.gender }}</td><td>{{ r.cType }}</td><td>{{ r.classType }}</td><td>{{ r.unit }}</td>
              </template>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="pagination">
        <button class="page-nav" :disabled="detailPage === 1" @click="detailPage--; loadDetails()">‹ 上一页</button>
        <span class="muted">第 {{ detailPage }} 页</span>
        <button class="page-nav" :disabled="detailPage * 20 >= detailTotal" @click="detailPage++; loadDetails()">下一页 ›</button>
      </div>
    </section>
  </div>
  <div v-else class="loading"><span class="brand-mark">旦</span><p>正在加载数据驾驶舱…</p></div>
</template>
<script>
import { api } from "../api";
import { state } from "../store";
export default {
  data: () => ({ summary: null, deptPage: 1, detailTab: "students", detailQuery: "", detailPage: 1, detailTotal: 0, detailRecords: [] }),
  computed: {
    levelSegments() {
      const colors = { 本科生: "#2f6fce", 硕士生: "#39c98e", 博士生: "#d99a2b" };
      let offset = 0;
      return Object.entries(this.summary.byLevel).map(([label, value], i) => {
        const percent = (value / this.summary.students) * 100;
        const seg = { label, value, percent, offset, color: Object.values(colors)[i] || "#7a4fd0" };
        offset += percent;
        return seg;
      });
    },
    structureDims() {
      const defs = [
        { key: "byGrade", label: "年级" },
        { key: "byCategory", label: "学生大类" },
        { key: "byGender", label: "性别" },
        { key: "byRegion", label: "生源地（前 8）" },
      ];
      return defs.map((d) => {
        const rows = this.sortedEntries(this.summary[d.key]).slice(0, 8);
        const max = Math.max(1, ...rows.map(([, v]) => v));
        return { ...d, rows, width: (v) => Math.round((v / max) * 100) };
      });
    },
    deptPages() {
      return Math.max(1, Math.ceil(this.summary.deptTable.length / 12));
    },
    pagedDepts() {
      return this.summary.deptTable.slice((this.deptPage - 1) * 12, this.deptPage * 12);
    },
    classTypeList() {
      return Object.keys(this.summary.classTypes).sort();
    },
    crossRows() {
      return Object.keys(this.summary.counselorTypes).sort().map((type) => {
        const values = {};
        let total = 0;
        for (const c of this.summary.cross.filter((x) => x.cType === type || x.c_type === type)) {
          const ct = c.classType || c.class_type;
          values[ct] = (values[ct] || 0) + c.total;
          total += c.total;
        }
        return { type, values, total };
      });
    },
    historyRows() {
      const val = (h, path) => path.split(".").reduce((o, k) => (o ? o[k] : undefined), h.payload) ?? "—";
      return [
        { label: "在校学生总数", value: (h) => val(h, "students") },
        { label: "辅导员总数", value: (h) => val(h, "counselors") },
        { label: "师生比计入人次", value: (h) => val(h, "fteTotal") },
        { label: "综合师生比", value: (h) => (val(h, "ratio") === "—" ? "—" : "1 : " + val(h, "ratio")) },
        { label: "覆盖院系数", value: (h) => val(h, "deptCount") },
        { label: "快照保存时间", value: (h) => String(h.savedAt).slice(0, 10) },
      ];
    },
  },
  created() {
    if (state.user?.role !== "COUNSELOR_ADMIN") {
      this.$router.replace("/");
      return;
    }
    this.init();
  },
  methods: {
    async init() {
      this.summary = await api("/cockpit/summary");
      this.loadDetails();
    },
    async loadDetails() {
      const path = this.detailTab === "students" ? "/cockpit/students" : "/cockpit/counselors";
      const d = await api(`${path}?query=${encodeURIComponent(this.detailQuery)}&page=${this.detailPage}&size=20`);
      this.detailTotal = d.total;
      this.detailRecords = d.records;
    },
    sortedEntries(obj) {
      return Object.entries(obj || {}).sort((a, b) => b[1] - a[1]);
    },
    fmt(n) {
      return Number(n || 0).toLocaleString("zh-CN");
    },
  },
};
</script>
