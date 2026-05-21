import { useEffect } from 'react';
import { useEditor, EditorContent } from '@tiptap/react';
import StarterKit from '@tiptap/starter-kit';
import CodeBlock from '@tiptap/extension-code-block';
import Table from '@tiptap/extension-table';
import TableRow from '@tiptap/extension-table-row';
import TableCell from '@tiptap/extension-table-cell';
import TableHeader from '@tiptap/extension-table-header';

const TipTapEditor = ({ content, onChange, editable = true }) => {

  const editor = useEditor({
    extensions: [
      StarterKit,
      CodeBlock,
      Table.configure({
        resizable: true,
      }),
      TableRow,
      TableHeader,
      TableCell,
    ],
    content: content || '',
    editable,
    onUpdate: ({ editor }) => {
      if (onChange) {
        onChange(JSON.stringify(editor.getJSON()));
      }
    },
  });

  // Synchronize content prop with the editor state
  useEffect(() => {
    if (!editor) return;

    const targetContent = content || '';
    const currentJson = editor.getJSON();

    // Compare stringified versions of target and current content
    const targetString = typeof targetContent === 'string' ? targetContent : JSON.stringify(targetContent);
    const currentString = JSON.stringify(currentJson);

    if (currentString !== targetString) {
      editor.commands.setContent(targetContent, false);
    }
  }, [content, editor]);

  // Synchronize editability
  useEffect(() => {
    if (editor) {
      editor.setEditable(editable);
    }
  }, [editable, editor]);

  if (!editor) {
    return null;
  }

  /* =============================
     ADD TABLE
     ============================= */
  const addTable = () => {
    editor
      .chain()
      .focus()
      .insertTable({ rows: 3, cols: 3, withHeaderRow: true })
      .run();
  };

  /* =============================
     REMOVE TABLE (WITH CONFIRMATION)
     ============================= */
  const handleRemoveTable = () => {
    const confirmDelete = window.confirm(
      "Do you want to remove this? It will delete this permanently."
    );

    if (confirmDelete) {
      editor.chain().focus().deleteTable().run();
    }
  };

  return (
    <div className="border border-gray-300 rounded-lg p-4 min-h-[400px]">

      {editable && (
        <div className="border-b border-gray-200 pb-2 mb-4 flex flex-wrap gap-2">

          <button
            onClick={() => editor.chain().focus().toggleBold().run()}
            className={`px-3 py-1 rounded ${editor.isActive('bold') ? 'bg-gray-200' : ''}`}
          >
            <strong>B</strong>
          </button>

          <button
            onClick={() => editor.chain().focus().toggleItalic().run()}
            className={`px-3 py-1 rounded ${editor.isActive('italic') ? 'bg-gray-200' : ''}`}
          >
            <em>I</em>
          </button>

          <button
            onClick={() => editor.chain().focus().toggleHeading({ level: 1 }).run()}
            className={`px-3 py-1 rounded ${editor.isActive('heading', { level: 1 }) ? 'bg-gray-200' : ''}`}
          >
            H1
          </button>

          <button
            onClick={() => editor.chain().focus().toggleHeading({ level: 2 }).run()}
            className={`px-3 py-1 rounded ${editor.isActive('heading', { level: 2 }) ? 'bg-gray-200' : ''}`}
          >
            H2
          </button>

          <button
            onClick={() => editor.chain().focus().toggleBulletList().run()}
            className={`px-3 py-1 rounded ${editor.isActive('bulletList') ? 'bg-gray-200' : ''}`}
          >
            •
          </button>

          <button
            onClick={() => editor.chain().focus().toggleOrderedList().run()}
            className={`px-3 py-1 rounded ${editor.isActive('orderedList') ? 'bg-gray-200' : ''}`}
          >
            1.
          </button>

          <button
            onClick={() => editor.chain().focus().toggleCodeBlock().run()}
            className={`px-3 py-1 rounded ${editor.isActive('codeBlock') ? 'bg-gray-200' : ''}`}
          >
            {'</>'}
          </button>

          {/* ADD TABLE BUTTON */}
          <button
            onClick={addTable}
            className="px-3 py-1 rounded"
          >
            Table
          </button>

          {/* REMOVE TABLE BUTTON (ONLY IF INSIDE TABLE) */}
          {editor.isActive('table') && (
            <button
              onClick={handleRemoveTable}
              className="px-3 py-1 rounded text-red-600"
            >
              Remove Table
            </button>
          )}

        </div>
      )}

      <EditorContent editor={editor} className="prose max-w-none" />
    </div>
  );
};

export default TipTapEditor;
