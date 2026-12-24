import { createRouter, createWebHistory } from 'vue-router'
import { getAccessToken, getStoredUser } from './api'
import LoginView from './views/LoginView.vue'
import IssueView from './views/IssueView.vue'
import VerifyView from './views/VerifyView.vue'
import EvidenceView from './views/EvidenceView.vue'
import UsersView from './views/UsersView.vue'
import AuditView from './views/AuditView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: LoginView },
    { path: '/', redirect: '/evidences' },
    { path: '/issue', component: IssueView, meta: { roles: ['ADMIN', 'ISSUER'] } },
    { path: '/verify', component: VerifyView },
    { path: '/evidences', component: EvidenceView },
    { path: '/users', component: UsersView, meta: { roles: ['ADMIN'] } },
    { path: '/audit', component: AuditView, meta: { roles: ['ADMIN'] } }
  ]
})

router.beforeEach((to) => {
  if (to.path === '/login') {
    return true
  }
  if (!getAccessToken()) {
    return '/login'
  }
  const user = getStoredUser()
  if (to.meta.roles && user && !to.meta.roles.includes(user.role)) {
    return '/evidences'
  }
  return true
})

export default router
