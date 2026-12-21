<script setup>
import { ref } from "vue";
import Panel from "./components/Panel.vue";
import TodoItem from "./components/TodoItem.vue";

const todos = ref(["Water the plants", "Call the dentist", "Buy oat milk"]);
const note = "<em class='raw'>Saved automatically</em>";
</script>

<template>
  <main class="page">
    <Panel title="Today">
      <p class="intro">Three things left.</p>
      <ul class="list">
        <TodoItem v-for="todo in todos" :key="todo" :text="todo" />
      </ul>
    </Panel>
    <footer class="note" v-html="note"></footer>
  </main>
</template>

<style>
:root { color-scheme: light dark; font-family: system-ui, sans-serif; }
body { margin: 0; padding: 24px; }
.page { max-width: 420px; }
.note { opacity: 0.7; margin-top: 12px; }
</style>
