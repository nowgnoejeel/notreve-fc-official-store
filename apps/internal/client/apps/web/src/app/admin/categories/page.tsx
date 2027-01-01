import type { Metadata } from 'next';

import { CategoryList } from '@/features/admin/category-list';
import { adminMessages } from '@/features/admin/messages';

export const metadata: Metadata = { title: adminMessages.categories };

export default function AdminCategoriesPage() {
  return <CategoryList />;
}
