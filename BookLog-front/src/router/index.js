import { createRouter, createWebHistory } from 'vue-router';
import MainView from '../views/MainView.vue';
import { useAuthStore } from '../stores/auth';

const routes = [
  { path: '/', name: 'home', component: MainView },

  // 인증
  { path: '/register',       name: 'register',      component: () => import('../views/auth/RegisterView.vue') },
  { path: '/login',          name: 'login',         component: () => import('../views/auth/LoginView.vue') },
  { path: '/find-password',  name: 'findPassword',  component: () => import('../views/auth/FindPasswordView.vue') },
  { path: '/reset-password', name: 'resetPassword', component: () => import('../views/auth/ResetPasswordView.vue') },

  // 소셜 로그인 콜백 (카카오·네이버 공용)
  {
    path: '/oauth/:provider/callback',
    name: 'oauthCallback',
    component: () => import('../views/auth/OAuthCallbackView.vue'),
  },

  // 소셜 회원탈퇴 재인증 콜백 (로그인 상태 필요)
  // — 경로를 로그인 콜백(/oauth/:provider/callback)과 분리해 흐름 충돌 방지
  {
    path: '/oauth/:provider/reauth-withdraw/callback',
    name: 'oauthReauthWithdrawCallback',
    component: () => import('../views/auth/OAuthReauthWithdrawCallbackView.vue'),
  },

  // 도서
  // [5단계 확인 결과]
  // 기존 /book 공개 라우트를 재사용하며 검색 조건은 q, queryType, page 쿼리 파라미터로 관리한다.
  // requiresAuth가 없으므로 전역 가드의 인증 조건이 공개 도서 검색을 차단하지 않는다.
  // [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공하여 기존 라우트 구성에 오류가 없음을 확인했다.
  { path: '/book',      name: 'bookMain',   component: () => import('../views/book/BookMainView.vue') },
  { path: '/book/:isbn', name: 'bookDetail', component: () => import('../views/book/BookDetailView.vue'), meta: { requiresAuth: true } },

  // 퍼즈 로그
  { path: '/pauselog',        name: 'pauseLogMain',   component: () => import('../views/pauselog/PauseLogMainView.vue'), meta: { requiresAuth: true } },
  { path: '/pauselog/:logId', name: 'pauseLogDetail', component: () => import('../views/pauselog/PauseLogDetailView.vue'), meta: { requiresAuth: true } },
  { path: '/logs/new',        name: 'logNew',         component: () => import('../views/pauselog/LogNewView.vue'), meta: { requiresAuth: true } },

  // 내 서재
  { path: '/library', name: 'library', component: () => import('../views/library/LibraryView.vue'), meta: { requiresAuth: true } },

  // AI 독서 리포트
  { path: '/reports/:isbn', name: 'reportDetail', component: () => import('../views/report/ReportDetailView.vue'), meta: { requiresAuth: true } },

  // 마이페이지
  { path: '/my',              name: 'myPageMain',     component: () => import('../views/mypage/MyPageMainView.vue'),     meta: { requiresAuth: true } },
  { path: '/my/edit',         name: 'myPageEdit',     component: () => import('../views/mypage/MyPageEditView.vue'),     meta: { requiresAuth: true } },
  { path: '/my/settings',     name: 'myPageSettings', component: () => import('../views/mypage/MyPageSettingsView.vue'), meta: { requiresAuth: true } },
  // 소셜 최초 가입 후 프로필 보완 단계 (isNewUser=true 일 때 OAuthCallbackView가 라우팅)
  { path: '/my/profile-setup', name: 'profileSetup',  component: () => import('../views/mypage/ProfileSetupView.vue'),  meta: { requiresAuth: true } },
];

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
});

// [인증 복구 작업 적용 위치: 기존 전역 라우터 가드 전체]
// 실제 적용 시 가드를 async 함수로 변경하고 권한 판단 전에 최초 인증 복구를 기다린다.
router.beforeEach(async (to) => {
  const authStore = useAuthStore();

  await authStore.restoreSession();
  
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return { name: 'login' };
  }
  
  return true;
});
// [정적 로직 검사 결과]
// - 최초 라우팅 전에 복구 완료를 기다리므로 새로고침 직후의 false 로그인 판정을 방지한다.
// - restoreSession은 최초 1회 이후 현재 상태를 즉시 반환하므로 이후 화면 이동마다 Refresh 요청하지 않는다.
// - 기존 requiresAuth 정책과 공개 라우트 구성은 변경하지 않는다.
// [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공하여 현재 라우터 실행 코드에 오류가 없음을 확인했다.

export default router;
