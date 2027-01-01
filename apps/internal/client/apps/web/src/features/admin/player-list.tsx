'use client';

import { ErrorMessage } from '@/components/error-message';
import { Field } from '@/components/field';
import { Loading } from '@/components/loading';
import { fieldErrorsOf, textOf } from '@/lib/form';

import { FormDialog } from './form-dialog';
import { AdminTable, EmptyList } from './list';
import { adminMessages } from './messages';
import { useDeletePlayer, usePlayers, useSavePlayer, type Player } from './settings';
import { SettingsPage, type SaveDialogProps } from './settings-page';
import { parseQuantity } from './stock';

export function PlayerList() {
  const { data: players, error } = usePlayers();
  const remove = useDeletePlayer();
  return (
    <SettingsPage<Player>
      title={adminMessages.players}
      addLabel={adminMessages.addPlayer}
      remove={remove}
      renderDialog={(props) => <PlayerDialog {...props} />}
    >
      {(rowActions) =>
        !players ? (
          error ? (
            <ErrorMessage error={error} />
          ) : (
            <Loading />
          )
        ) : players.length === 0 ? (
          <EmptyList totalCount={0} message={adminMessages.noPlayers} firstPageHref="/admin/players" />
        ) : (
          <AdminTable
            label={adminMessages.players}
            columns={[
              { label: adminMessages.number },
              { label: adminMessages.name },
              { label: adminMessages.actions, align: 'right' },
            ]}
          >
            {players.map((player) => (
              <tr key={player.id} className="border-b border-line *:py-2.5 *:pr-3">
                <td data-testid="player-number" className="w-22 tabular-nums">
                  {player.number}
                </td>
                <td className="wrap-anywhere">{player.name}</td>
                <td>{rowActions(player)}</td>
              </tr>
            ))}
          </AdminTable>
        )
      }
    </SettingsPage>
  );
}

function PlayerDialog({ item: player, onSaved, onClose }: SaveDialogProps<Player>) {
  const save = useSavePlayer(player?.id);
  const errors = fieldErrorsOf(save.error);

  function submit(form: FormData) {
    save.mutate(
      { name: textOf(form, 'name'), number: parseQuantity(textOf(form, 'number')) },
      { onSuccess: ({ name }) => onSaved(name) },
    );
  }

  return (
    <FormDialog
      title={player ? adminMessages.editPlayer : adminMessages.addPlayer}
      submitLabel={adminMessages.save}
      closeLabel={adminMessages.back}
      onSubmit={submit}
      onClose={onClose}
      pending={save.isPending}
      error={save.error}
    >
      <div className="grid gap-4">
        <Field
          labelAbove
          label={adminMessages.name}
          name="name"
          autoComplete="off"
          defaultValue={player?.name}
          error={errors.name}
        />
        <Field
          labelAbove
          label={adminMessages.number}
          name="number"
          type="number"
          step={1}
          autoComplete="off"
          defaultValue={player?.number}
          error={errors.number}
        />
      </div>
    </FormDialog>
  );
}
