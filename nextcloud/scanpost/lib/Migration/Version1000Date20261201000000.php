<?php
namespace OCA\Scanpost\Migration;
use Closure;
use OCP\Migration\{IOutput,SimpleMigrationStep};
final class Version1000Date20261201000000 extends SimpleMigrationStep {
    public function changeSchema(IOutput $output, Closure $schemaClosure, array $options) {
        $schema = $schemaClosure();
        if ($schema->hasTable('scanpost_archive')) return null;
        $table = $schema->createTable('scanpost_archive');
        $table->addColumn('scan', 'string', ['length'=>36]);
        $table->addColumn('uid', 'string', ['length'=>64]);
        $table->addColumn('doc', 'bigint');
        $table->addColumn('fileid', 'bigint');
        $table->addColumn('digest', 'string', ['length'=>64]);
        $table->addColumn('revision', 'string', ['length'=>64]);
        $table->addColumn('searchtext', 'text', ['length'=>16777215]);
        $table->addColumn('done', 'integer', ['default'=>0]);
        $table->setPrimaryKey(['scan']);
        $table->addIndex(['uid','done']);
        return $schema;
    }
}
