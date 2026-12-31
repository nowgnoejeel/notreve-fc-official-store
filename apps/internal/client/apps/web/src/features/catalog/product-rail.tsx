import Link from 'next/link';

import { DragScrollList } from '@/components/drag-scroll-list';

import { catalogMessages } from './messages';
import { ProductCard } from './product-card';
import type { ListedProduct } from './products';

/** 옆으로 넘기는 상품 줄 */
export function ProductRail({ title, href, products }: { title: string; href: string; products: ListedProduct[] }) {
  return (
    <section>
      <div className="flex items-center justify-between px-4 pb-3.5 pt-8 wide:pt-13">
        <h2 className="font-semibold">{title}</h2>
        <Link href={href} className="text-[13px] underline underline-offset-3" aria-label={`${catalogMessages.viewAll}: ${title}`}>
          {catalogMessages.viewAll}
        </Link>
      </div>
      <DragScrollList className="grid auto-cols-[62%] grid-flow-col pb-3.5 pointer-coarse:snap-x pointer-coarse:snap-mandatory wide:auto-cols-[22.2%]">
        {products.map((product) => (
          <li key={product.id} className="snap-start px-4 py-2.5 wide:px-7 wide:py-3">
            <ProductCard product={product} />
          </li>
        ))}
      </DragScrollList>
    </section>
  );
}
