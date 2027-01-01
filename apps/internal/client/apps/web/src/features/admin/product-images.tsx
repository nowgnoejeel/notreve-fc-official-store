import { useState, type ChangeEvent } from 'react';

import { ErrorMessage } from '@/components/error-message';

import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';
import { Section } from './page-parts';
import { useChangeImageOrder, useDeleteImage, useUploadImages, type AdminProduct } from './products';

const ICON_BUTTON = 'min-h-8 min-w-7 hover:bg-surface disabled:cursor-default disabled:opacity-30';

/** 사진은 바로 저장한다. 첫 사진이 대표 사진이다. */
export function ProductImages({
  product: { id, images },
  onNotice,
}: {
  product: AdminProduct;
  onNotice: (message: string | null) => void;
}) {
  const upload = useUploadImages(id);
  const changeOrder = useChangeImageOrder(id);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const pending = upload.isPending || changeOrder.isPending;

  /** 앞선 처리의 결과를 지운다. */
  function clearResults() {
    onNotice(null);
    upload.reset();
    changeOrder.reset();
  }

  function addImages({ target }: ChangeEvent<HTMLInputElement>) {
    const files = Array.from(target.files ?? []);
    // 같은 파일을 다시 골라도 알 수 있게 비운다.
    target.value = '';
    if (files.length === 0) {
      return;
    }
    clearResults();
    upload.mutate(files, {
      onSuccess: (failures) => failures.length < files.length && onNotice(adminMessages.imagesSaved),
    });
  }

  function move(index: number, to: number) {
    clearResults();
    const imageIds = images.map((image) => image.id);
    imageIds.splice(to, 0, ...imageIds.splice(index, 1));
    changeOrder.mutate(imageIds, { onSuccess: () => onNotice(adminMessages.imagesSaved) });
  }

  return (
    <Section title={adminMessages.images}>
      <ul className="flex flex-wrap gap-3">
        {images.map((image, index) => (
          <li key={image.id} className="w-29.5 border border-line text-[13px]">
            <img src={image.url} alt={adminMessages.image(index + 1)} className="h-30 w-full object-contain" />
            <div className="flex items-center border-t border-line px-1">
              <button
                type="button"
                aria-label={adminMessages.moveImageEarlier(index + 1)}
                disabled={pending || index === 0}
                onClick={() => move(index, index - 1)}
                className={ICON_BUTTON}
              >
                ←
              </button>
              <button
                type="button"
                aria-label={adminMessages.moveImageLater(index + 1)}
                disabled={pending || index === images.length - 1}
                onClick={() => move(index, index + 1)}
                className={ICON_BUTTON}
              >
                →
              </button>
              {index === 0 && <span className="ml-0.5">{adminMessages.mainImage}</span>}
              <button
                type="button"
                aria-label={adminMessages.deleteImage(index + 1)}
                disabled={pending}
                onClick={() => {
                  clearResults();
                  setDeletingId(image.id);
                }}
                className={`${ICON_BUTTON} ml-auto`}
              >
                ✕
              </button>
            </div>
          </li>
        ))}
        <li>
          <label className="relative grid h-full min-h-37.5 w-29.5 cursor-pointer place-items-center border border-dashed border-control text-[13px] font-semibold focus-within:outline-3 focus-within:outline-offset-2 focus-within:outline-[#ffa800] hover:bg-surface has-disabled:cursor-default has-disabled:opacity-60">
            {upload.isPending ? adminMessages.uploading : adminMessages.addImages}
            <input
              type="file"
              multiple
              accept="image/jpeg,image/png"
              disabled={pending}
              onChange={addImages}
              className="sr-only"
            />
          </label>
        </li>
      </ul>
      <p className="mt-2.5 text-sm text-muted">{adminMessages.imagesNotice}</p>
      {upload.data !== undefined && upload.data.length > 0 && (
        <ul role="alert" className="mt-2.5 grid gap-1 text-sm text-danger">
          {upload.data.map(({ name, message }, index) => (
            <li key={index} className="wrap-anywhere">
              {name}: {message}
            </li>
          ))}
        </ul>
      )}
      <ErrorMessage error={changeOrder.error} className="mt-2.5" />
      {deletingId !== null && (
        <DeleteImageDialog
          productId={id}
          imageId={deletingId}
          onDeleted={() => {
            setDeletingId(null);
            onNotice(adminMessages.imagesSaved);
          }}
          onClose={() => setDeletingId(null)}
        />
      )}
    </Section>
  );
}

function DeleteImageDialog({
  productId,
  imageId,
  onDeleted,
  onClose,
}: {
  productId: number;
  imageId: number;
  onDeleted: () => void;
  onClose: () => void;
}) {
  const remove = useDeleteImage(productId);
  return (
    <FormDialog
      title={adminMessages.deleteImageTitle}
      submitLabel={adminMessages.delete}
      closeLabel={adminMessages.back}
      onSubmit={() => remove.mutate(imageId, { onSuccess: onDeleted })}
      onClose={onClose}
      pending={remove.isPending}
      error={remove.error}
    >
      <p className="text-sm">{adminMessages.deleteNotice}</p>
    </FormDialog>
  );
}
