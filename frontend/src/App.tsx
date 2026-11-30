import { Route, Routes } from 'react-router'
import { Layout } from './components/Layout'
import { RequireAuth } from './components/RequireAuth'
import { AuthPage } from './pages/AuthPage'
import { HomePage } from './pages/HomePage'
import { NotFoundPage } from './pages/NotFoundPage'
import { PantryPage } from './pages/PantryPage'
import { PreferencesPage } from './pages/PreferencesPage'
import { RecipeDetailPage } from './pages/RecipeDetailPage'
import { RecipeFormPage } from './pages/RecipeFormPage'
import { RecipesPage } from './pages/RecipesPage'
import { ShoppingPage } from './pages/ShoppingPage'
import { WeekPage } from './pages/WeekPage'

export function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route path="connexion" element={<AuthPage mode="login" />} />
        <Route path="inscription" element={<AuthPage mode="register" />} />
        <Route path="recettes" element={<RecipesPage />} />
        <Route path="recettes/:id" element={<RecipeDetailPage />} />
        <Route element={<RequireAuth />}>
          <Route path="semaine" element={<WeekPage />} />
          <Route path="courses" element={<ShoppingPage />} />
          <Route path="garde-manger" element={<PantryPage />} />
          <Route path="preferences" element={<PreferencesPage />} />
          <Route path="recettes/nouvelle" element={<RecipeFormPage />} />
          <Route path="recettes/:id/modifier" element={<RecipeFormPage />} />
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
