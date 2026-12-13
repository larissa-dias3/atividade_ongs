import FormAnimal from './FormAnimal.jsx';
import Modal from './Modal.jsx';

export default function EditarAnimalModal({ animal, onSalvar, onFechar }) {
  return (
    <Modal titulo={`Editar ${animal.nome}`} onFechar={onFechar} largo>
      <FormAnimal inicial={animal} textoBotao="Salvar" onSalvar={onSalvar} onCancelar={onFechar} />
    </Modal>
  );
}