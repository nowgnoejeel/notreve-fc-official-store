'use client';

import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';

import { adminMessages, productStatusDescription } from './messages';
import { BackLink, Notice, PageTitle } from './page-parts';
import { ProductBadges } from './product-badges';
import { EditProductForm } from './product-form';
import { ProductImages } from './product-images';
import { fieldsFor } from './product-input';
import { ProductSizes } from './product-sizes';
import { ProductStatusBadge } from './product-status-badge';
import { useAdminProduct, useChangeProductStatus, type AdminProduct } from './products';

/** 기본 정보, 사진, 배지, 판매 상태를 따로 저장한다. 하나가 실패해도 나머지 입력은 남는다. */
export function ProductDetail({ id }: { id: number }) {
  const { data: product, error } = useAdminProduct(id);
  return (
    <>
      <BackLink href="/admin/products">{adminMessages.products}</BackLink>
      {product ? <LoadedProduct product={product} /> : error ? <ErrorMessage error={error} /> : <Loading />}
    </>
  );
}

function LoadedProduct({ product }: { product: AdminProduct }) {
  const [notice, setNotice] = useState<string | null>(null);
  return (
    <>
      <PageTitle title={product.name}>
        <ProductStatusBadge status={product.status} />
      </PageTitle>
      {/* 화면이 길어 아래쪽에서 저장해도 보이게 한다. */}
      <div className="sticky top-0 z-10">
        <Notice message={notice} />
      </div>
      <div className="grid gap-x-10 wide:grid-cols-[minmax(0,1fr)_320px]">
        <aside className="wide:order-last">
          <StatusBox product={product} onNotice={setNotice} />
          <ProductSizes product={product} onNotice={setNotice} />
        </aside>
        <div>
          <EditProductForm product={product} onNotice={setNotice} />
          <div className="mt-7">
            <ProductImages product={product} onNotice={setNotice} />
            {/* 배지를 해제해야 카테고리를 옮길 수 있으므로, 고르는 중인 카테고리가 아니라 저장된 것을 따른다. */}
            {fieldsFor(product.category.productType).customisation && (
              <ProductBadges product={product} onNotice={setNotice} />
            )}
          </div>
        </div>
      </div>
    </>
  );
}

function StatusBox({
  product: { id, status },
  onNotice,
}: {
  product: AdminProduct;
  onNotice: (message: string | null) => void;
}) {
  const change = useChangeProductStatus(id);
  const onSale = status === 'ON_SALE';

  function toggle() {
    onNotice(null);
    change.mutate(onSale ? 'STOPPED' : 'ON_SALE', {
      onSuccess: () => onNotice(onSale ? adminMessages.noLongerOnSale : adminMessages.nowOnSale),
    });
  }

  return (
    <div className="mb-6 bg-surface p-5">
      <h2 className="mb-3.5 font-semibold">{adminMessages.status}</h2>
      <p className="mb-3.5 text-sm">{productStatusDescription[status]}</p>
      <ErrorMessage error={change.error} className="mb-3.5" />
      <button
        type="button"
        disabled={change.isPending}
        onClick={toggle}
        className={`${onSale ? buttonStyles.secondary : buttonStyles.primary} w-full`}
      >
        {onSale ? adminMessages.stopSelling : adminMessages.putOnSale}
      </button>
    </div>
  );
}
