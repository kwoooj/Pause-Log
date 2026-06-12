import { createRouter, createWebHistory } from 'vue-router';
import MainView from '../views/MainView.vue';
import { useAuthStore } from '../stores/auth';

const routes = [
  { path: '/', name: 'home', component: MainView },

  // 인증
  { path: '/register', name: 'register', component: () => import('../views/auth/RegisterView.vue') },
  { path: '/login',    name: 'login',    component: () => import('../views/auth/LoginView.vue') },

  // 도서
  { path: '/book',      name: 'bookMain',   component: () => import('../views/book/BookMainView.vue') },
  { path: '/book/:isbn', name: 'bookDetail', component: () => import('../views/book/BookDetailView.vue') },

  // 퍼즈 로그
  { path: '/pauselog',        name: 'pauseLogMain',   component: () => import('../views/pauselog/PauseLogMainView.vue') },
  { path: '/pauselog/:logId', name: 'pauseLogDetail', component: () => import('../views/pauselog/PauseLogDetailView.vue') },
  { path: '/logs/new',        name: 'logNew',         component: () => import('../views/pauselog/LogNewView.vue'), meta: { requiresAuth: true } },

  // 내 서재
  { path: '/library', name: 'library', component: () => import('../views/library/LibraryView.vue'), meta: { requiresAuth: true } },

  // AI 독서 리포트
  { path: '/reports/:isbn', name: 'reportDetail', component: () => import('../views/report/ReportDetailView.vue'), meta: { requiresAuth: true } },

  // 마이페이지
  { path: '/my',      name: 'myPageMain', component: () => import('../views/mypage/MyPageMainView.vue'), meta: { requiresAuth: true } },
  { path: '/my/edit', name: 'myPageEdit', component: () => import('../views/mypage/MyPageEditView.vue'), meta: { requiresAuth: true } },
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

router.beforeEach((to) => {
  const authStore = useAuthStore();
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return { name: 'login' };
  }
  return true;
});

export default router;
