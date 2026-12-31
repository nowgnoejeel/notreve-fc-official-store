'use client';

import { useState } from 'react';

import { DragScrollList } from '@/components/drag-scroll-list';

import { catalogMessages } from './messages';

export function ProductGallery({ name, images }: { name: string; images: string[] }) {
  const [selected, setSelected] = useState(0);
  return (
    <div className="grid content-start gap-4 wide:grid-cols-[108px_minmax(0,1fr)] wide:gap-11">
      {images.length > 1 && (
        <DragScrollList className="order-1 grid auto-cols-[66px] grid-flow-col content-start gap-3.5 p-1 wide:order-none wide:auto-cols-auto wide:grid-flow-row">
          {images.map((image, index) => (
            <li key={image}>
              <button
                type="button"
                aria-label={catalogMessages.photo(index + 1)}
                aria-pressed={index === selected}
                onClick={() => setSelected(index)}
                className="cursor-pointer rounded-[3px] border-2 border-transparent p-0.5 transition-colors hover:border-line aria-pressed:border-black"
              >
                <img src={image} alt="" className="aspect-square w-full object-contain" />
              </button>
            </li>
          ))}
        </DragScrollList>
      )}
      <img src={images[selected]} alt={name} className="aspect-square w-full object-contain wide:col-start-2" />
    </div>
  );
}
