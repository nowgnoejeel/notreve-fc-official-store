import { useState, type ReactNode } from 'react';

import { buttonStyles } from '@/components/button';

import { DeleteDialog } from './delete-dialog';
import { adminMessages } from './messages';
import { Notice, PageTitle } from './page-parts';
import type { useDeleteBadge } from './settings';

type Item = { id: number; name: string };
type Opened<T> = { type: 'ADD' } | { type: 'EDIT' | 'DELETE'; item: T };
export type SaveDialogProps<T> = {
  /** 새로 추가하면 없다. */
  item?: T;
  onSaved: (name: string) => void;
  onClose: () => void;
};

/**
 * 카테고리, 배지, 선수 화면의 공통 틀. 추가, 수정, 삭제하는 창과 결과 알림을 맡는다.
 *
 * @param renderDialog 추가하거나 수정하는 창
 * @param children 목록. 줄마다 rowActions가 그리는 버튼을 둔다.
 */
export function SettingsPage<T extends Item>({
  title,
  addLabel,
  remove,
  renderDialog,
  children,
}: {
  title: string;
  addLabel: string;
  remove: ReturnType<typeof useDeleteBadge>;
  renderDialog: (props: SaveDialogProps<T>) => ReactNode;
  children: (rowActions: (item: T) => ReactNode, onNotice: (message: string | null) => void) => ReactNode;
}) {
  const [opened, setOpened] = useState<Opened<T> | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const close = () => setOpened(null);

  function open(next: Opened<T>) {
    remove.reset();
    setNotice(null);
    setOpened(next);
  }

  function done(message: string) {
    setOpened(null);
    setNotice(message);
  }

  const rowActions = (item: T) => (
    <div className="flex justify-end gap-4">
      <button
        type="button"
        aria-label={`${adminMessages.edit} ${item.name}`}
        onClick={() => open({ type: 'EDIT', item })}
        className="cursor-pointer py-1 font-semibold text-link underline-offset-4 hover:underline"
      >
        {adminMessages.edit}
      </button>
      <button
        type="button"
        aria-label={`${adminMessages.delete} ${item.name}`}
        onClick={() => open({ type: 'DELETE', item })}
        className="cursor-pointer py-1 font-semibold text-danger underline-offset-4 hover:underline"
      >
        {adminMessages.delete}
      </button>
    </div>
  );

  return (
    <>
      <PageTitle title={title}>
        <button type="button" onClick={() => open({ type: 'ADD' })} className={buttonStyles.primary}>
          {addLabel}
        </button>
      </PageTitle>
      <Notice message={notice} />
      <div className="max-w-[760px]">{children(rowActions, setNotice)}</div>
      {opened?.type === 'ADD' &&
        renderDialog({ onSaved: (name) => done(adminMessages.added(name)), onClose: close })}
      {opened?.type === 'EDIT' &&
        renderDialog({ item: opened.item, onSaved: () => done(adminMessages.changesSaved), onClose: close })}
      {opened?.type === 'DELETE' && (
        <DeleteDialog
          name={opened.item.name}
          onDelete={() =>
            remove.mutate(opened.item.id, { onSuccess: () => done(adminMessages.deleted(opened.item.name)) })
          }
          onClose={close}
          pending={remove.isPending}
          error={remove.error}
        />
      )}
    </>
  );
}
