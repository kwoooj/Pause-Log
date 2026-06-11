<template>
  <div class="app-shell">
    <Header />
    <main>
      <router-view />
    </main>
    <Footer />
  </div>
</template>

<script setup>
import Header from './components/common/Header.vue';
import Footer from './components/common/Footer.vue';
</script>
