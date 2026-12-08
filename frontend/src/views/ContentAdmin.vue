<template>
  <div>
    <header class="page-heading">
      <p class="eyebrow">CONTENT ADMINISTRATION</p>
      <h1>内容管理</h1>
      <p>维护荣誉殿堂、发展日历与资源中心的展示内容，保存后前台即时生效。</p>
    </header>
    <div class="tabs content-tabs">
      <button
        v-for="t in sections"
        :key="t.key"
        :class="{ selected: section === t.key }"
        @click="switchSection(t.key)"
      >
        {{ t.label }}
      </button>
    </div>
    <div class="content-toolbar">
      <input
        v-model="query"
        type="search"
        placeholder="搜索名称、人员、单位或内容"
        aria-label="搜索内容"
        @input="page = 1"
      />
      <span class="muted">共 {{ filtered.length }} 条</span>
      <button class="primary" @click="openCreate">＋ 新增{{ current.label }}</button>
    </div>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th v-for="c in current.columns" :key="c.label">{{ c.label }}</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in paged" :key="item.id">
            <td v-for="c in current.columns" :key="c.label">{{ cellText(item, c) }}</td>
            <td class="button-row">
              <button class="text-button" @click="openEdit(item)">编辑</button>
              <button class="text-button danger" @click="deleteTarget = item">删除</button>
            </td>
          </tr>
          <tr v-if="!paged.length">
            <td :colspan="current.columns.length + 1" class="muted">暂无数据，点击右上角「新增」创建第一条。</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="pages > 1" class="pagination">
      <button class="page-nav" :disabled="page === 1" @click="page--">‹ 上一页</button>
      <button
        v-for="p in pages"
        :key="p"
        class="page-num"
        :class="{ current: p === page }"
        @click="page = p"
      >
        {{ p }}
      </button>
      <button class="page-nav" :disabled="page === pages" @click="page++">下一页 ›</button>
    </div>

    <div v-if="modal" class="modal-scrim" @click.self="modal = null">
      <div class="modal">
        <div class="modal-head">
          <h2>{{ modal.mode === "create" ? "新增" : "编辑" }}{{ current.label }}</h2>
          <button class="icon-button" @click="modal = null">×</button>
        </div>
        <div class="modal-body">
          <label v-for="f in current.fields" :key="f.key">
            {{ f.label }}<span v-if="f.required" class="danger"> *</span>
            <select v-if="f.type === 'select'" v-model="modal.form[f.key]">
              <option value="">请选择</option>
              <option v-for="o in f.options" :key="o" :value="o">{{ o }}</option>
            </select>
            <textarea
              v-else-if="f.type === 'textarea'"
              v-model="modal.form[f.key]"
              rows="4"
            ></textarea>
            <input v-else v-model="modal.form[f.key]" :type="f.type || 'text'" />
          </label>
          <p v-if="formError" class="error">{{ formError }}</p>
          <div class="form-actions">
            <button @click="modal = null">取消</button>
            <button class="primary" :disabled="saving" @click="save">
              {{ saving ? "保存中…" : "保存" }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="deleteTarget" class="modal-scrim" @click.self="deleteTarget = null">
      <div class="modal delete-modal">
        <div class="modal-head"><h2>确认删除</h2></div>
        <div class="modal-body">
          <p>确定删除「{{ deleteTarget.title }}」吗？删除后前台页面将不再展示。</p>
          <div v-if="deleteWarning" class="notice">
            该内容已被以下辅导员画像关联：{{ deleteWarning.join("、") }}。删除后其首页将不再展示此项，确认继续删除？
          </div>
          <div class="form-actions">
            <button @click="deleteTarget = null">取消</button>
            <button class="primary" @click="doDelete(deleteWarning ? true : false)">
              {{ deleteWarning ? "仍要删除" : "确认删除" }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
<script>
import { api } from "../api";
import { state, notify } from "../store";
const SECTIONS = [
  {
    key: "honor",
    label: "个人荣誉",
    kind: "honor",
    columns: [
      { label: "奖励名称", key: "title" },
      { label: "获奖人", key: "姓名" },
      { label: "级别", key: "奖励级别" },
      { label: "时间", key: "奖励时间" },
      { label: "授予单位", key: "光荣册历史单位" },
    ],
    fields: [
      { key: "title", label: "奖励名称", required: true },
      { key: "姓名", label: "获奖人姓名", required: true },
      { key: "奖励级别", label: "奖励级别", type: "select", options: ["校级", "市级", "市级以上"], required: true },
      { key: "奖励时间", label: "奖励时间（如 2025-01）" },
      { key: "光荣册历史单位", label: "授予单位" },
      { key: "domain", label: "工作领域" },
    ],
  },
  {
    key: "collective",
    label: "集体荣誉",
    kind: "collective",
    columns: [
      { label: "奖励名称", key: "title" },
      { label: "获奖集体", key: "获奖集体" },
      { label: "级别", key: "奖励级别" },
      { label: "时间", key: "奖励时间" },
    ],
    fields: [
      { key: "title", label: "奖励名称", required: true },
      { key: "获奖集体", label: "获奖集体名称" },
      { key: "奖励级别", label: "奖励级别", type: "select", options: ["校级", "市级", "市级以上"], required: true },
      { key: "奖励时间", label: "奖励时间" },
      { key: "光荣册历史单位", label: "授予单位" },
      { key: "domain", label: "工作领域" },
    ],
  },
  {
    key: "calendar",
    label: "日历事项",
    kind: "calendar",
    columns: [
      { label: "事项名称", key: "title" },
      { label: "日期", key: "eventDate" },
      { label: "主办方", key: "category" },
    ],
    fields: [
      { key: "title", label: "事项名称", required: true },
      { key: "eventDate", label: "事项日期", type: "date", required: true },
      { key: "category", label: "主办方（决定市级/校级筛选）", type: "select", options: ["上海市", "复旦大学"], required: true },
    ],
  },
  {
    key: "outcome",
    label: "育人成果",
    kind: "outcome",
    columns: [
      { label: "成果名称", key: "title" },
      { label: "负责人", key: "负责人" },
      { label: "领域", key: "domain" },
    ],
    fields: [
      { key: "title", label: "成果名称", required: true },
      { key: "负责人", label: "负责人" },
      { key: "department", label: "所属单位" },
      { key: "domain", label: "领域" },
      { key: "成果简介", label: "成果简介", type: "textarea" },
    ],
  },
  {
    key: "studio",
    label: "育人工作室",
    kind: "studio",
    columns: [
      { label: "工作室名称", key: "title" },
      { label: "负责人", key: "负责人" },
      { label: "方向", key: "工作室方向" },
    ],
    fields: [
      { key: "title", label: "工作室名称", required: true },
      { key: "负责人", label: "负责人" },
      { key: "工作室方向", label: "工作室方向" },
      { key: "工作室简介", label: "工作室简介", type: "textarea" },
    ],
  },
];
export default {
  data: () => ({
    state,
    sections: SECTIONS,
    section: "honor",
    records: [],
    events: [],
    query: "",
    page: 1,
    pageSize: 10,
    modal: null,
    deleteTarget: null,
    deleteWarning: null,
    formError: "",
    saving: false,
  }),
  computed: {
    current() {
      return this.sections.find((s) => s.key === this.section);
    },
    items() {
      return this.section === "calendar" ? this.events : this.records;
    },
    filtered() {
      const q = this.query.trim().toLowerCase();
      if (!q) return this.items;
      return this.items.filter((item) =>
        JSON.stringify(item).toLowerCase().includes(q),
      );
    },
    pages() {
      return Math.max(1, Math.ceil(this.filtered.length / this.pageSize));
    },
    paged() {
      return this.filtered.slice((this.page - 1) * this.pageSize, this.page * this.pageSize);
    },
  },
  created() {
    if (state.user?.role !== "SYSTEM_ADMIN") {
      this.$router.replace("/");
      return;
    }
    this.load();
  },
  methods: {
    switchSection(key) {
      this.section = key;
      this.query = "";
      this.page = 1;
      this.load();
    },
    async load() {
      if (this.section === "calendar") {
        this.events = await api("/content/calendar-events");
      } else {
        this.records = await api("/content/records?kind=" + this.current.kind);
      }
    },
    cellText(item, column) {
      if (column.key === "title" || column.key === "domain" || column.key === "eventDate" || column.key === "category")
        return item[column.key] || "—";
      return item.payload?.[column.key] || "—";
    },
    openCreate() {
      const form = {};
      for (const f of this.current.fields) form[f.key] = "";
      this.formError = "";
      this.modal = { mode: "create", form };
    },
    openEdit(item) {
      const form = {};
      for (const f of this.current.fields) {
        form[f.key] =
          item[f.key] !== undefined && ["title", "domain", "department", "eventDate", "category"].includes(f.key)
            ? item[f.key] || ""
            : item.payload?.[f.key] || "";
      }
      this.formError = "";
      this.modal = { mode: "edit", id: item.id, form };
    },
    async save() {
      const { mode, id, form } = this.modal;
      for (const f of this.current.fields) {
        if (f.required && !String(form[f.key] || "").trim()) {
          this.formError = `请填写${f.label}`;
          return;
        }
      }
      this.saving = true;
      try {
        if (this.section === "calendar") {
          const body = { title: form.title, eventDate: form.eventDate, category: form.category };
          if (mode === "create") await api("/content/calendar-events", "POST", body);
          else await api("/content/calendar-events/" + id, "PUT", body);
        } else {
          const payload = {};
          for (const f of this.current.fields) {
            if (!["title", "domain", "department"].includes(f.key)) payload[f.key] = form[f.key];
          }
          const body = {
            kind: this.current.kind,
            title: form.title,
            domain: form.domain || "",
            department: form.department || "",
            payload,
          };
          if (mode === "create") await api("/content/records", "POST", body);
          else await api("/content/records/" + id, "PUT", body);
        }
        this.modal = null;
        notify("已保存，前台即时生效");
        await this.load();
      } catch (e) {
        this.formError = e.message;
      } finally {
        this.saving = false;
      }
    },
    async doDelete(force) {
      const item = this.deleteTarget;
      try {
        if (this.section === "calendar") {
          await api("/content/calendar-events/" + item.id, "DELETE");
        } else {
          const result = await api("/content/records/" + item.id + (force ? "?force=true" : ""), "DELETE");
          if (result?.conflict) {
            this.deleteWarning = result.references;
            return;
          }
        }
        this.deleteTarget = null;
        this.deleteWarning = null;
        notify("已删除");
        await this.load();
      } catch (e) {
        notify(e.message);
      }
    },
  },
  watch: {
    deleteTarget() {
      this.deleteWarning = null;
    },
  },
};
</script>
