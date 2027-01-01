import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';

/** 되돌릴 수 없는 삭제를 한 번 더 묻는다. */
export function DeleteDialog({
  name,
  onDelete,
  onClose,
  pending,
  error,
}: {
  name: string;
  onDelete: () => void;
  onClose: () => void;
  pending: boolean;
  error: Error | null;
}) {
  return (
    <FormDialog
      title={adminMessages.deleteTitle(name)}
      submitLabel={adminMessages.delete}
      closeLabel={adminMessages.back}
      onSubmit={onDelete}
      onClose={onClose}
      pending={pending}
      error={error}
    >
      <p className="text-sm">{adminMessages.deleteNotice}</p>
    </FormDialog>
  );
}
