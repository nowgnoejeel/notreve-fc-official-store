'use client';

import { useRef, type ComponentProps, type MouseEvent, type PointerEvent } from 'react';

/** 이만큼 움직이기 전까지는 누른 것으로 본다. */
const DRAG_THRESHOLD = 5;

/** 스크롤바 없이 옆으로 넘기는 목록. 터치와 휠은 브라우저에 맡기고 마우스로 끄는 동작만 더한다. */
export function DragScrollList({ className = '', ...props }: ComponentProps<'ul'>) {
  const start = useRef<{ x: number; scrollLeft: number } | null>(null);
  const dragged = useRef(false);

  function onPointerDown(event: PointerEvent<HTMLUListElement>) {
    if (event.pointerType === 'mouse' && event.button === 0) {
      start.current = { x: event.clientX, scrollLeft: event.currentTarget.scrollLeft };
    }
  }

  function onPointerMove(event: PointerEvent<HTMLUListElement>) {
    if (!start.current) {
      return;
    }
    if (event.buttons === 0) {
      // 목록 밖에서 버튼을 놓은 경우
      start.current = null;
      return;
    }
    const distance = event.clientX - start.current.x;
    if (!dragged.current && Math.abs(distance) > DRAG_THRESHOLD) {
      dragged.current = true;
      event.currentTarget.setPointerCapture(event.pointerId);
    }
    if (dragged.current) {
      event.currentTarget.scrollLeft = start.current.scrollLeft - distance;
    }
  }

  function onPointerEnd() {
    start.current = null;
    // 바로 뒤에 오는 클릭까지만 막는다.
    setTimeout(() => {
      dragged.current = false;
    });
  }

  function onClickCapture(event: MouseEvent) {
    if (dragged.current) {
      event.preventDefault();
      event.stopPropagation();
    }
  }

  return (
    <ul
      {...props}
      className={`overflow-x-auto select-none [scrollbar-width:none] ${className}`}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerEnd}
      onPointerCancel={onPointerEnd}
      onClickCapture={onClickCapture}
      // 링크와 이미지를 끌어다 놓는 브라우저 기본 동작이 먼저 시작되지 않게 한다.
      onDragStart={(event) => event.preventDefault()}
    />
  );
}
