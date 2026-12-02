<?php
namespace OCA\Scanpost\Search;
use OCP\{IDBConnection,IURLGenerator,IUser};
use OCP\Files\IRootFolder;
use OCP\Search\{IProvider,ISearchQuery,SearchResult,SearchResultEntry};
final class Scans implements IProvider {
    public function __construct(private IDBConnection $db, private IRootFolder $root, private IURLGenerator $urls) {}
    public function getId(): string { return 'scanpost'; }
    public function getName(): string { return 'Scanned documents'; }
    public function getOrder(string $route, array $routeParameters): int { return 4; }
    public function search(IUser $user, ISearchQuery $query): SearchResult {
        $hits = [];
        $term = trim($query->getTerm());
        if ($term === '') return SearchResult::complete($this->getName(), []);
        $q = $this->db->getQueryBuilder();
        $offset = max(0,(int)$query->getCursor());
        $limit = max(1,min(100,$query->getLimit()));
        $rows = $q->select('fileid')->from('scanpost_archive')
            ->where($q->expr()->eq('uid',$q->createNamedParameter($user->getUID())))
            ->andWhere($q->expr()->iLike('searchtext',$q->createNamedParameter('%'.$this->db->escapeLikeParameter($term).'%')))
            ->orderBy('doc','DESC')->setFirstResult($offset)->setMaxResults($limit)->executeQuery()->fetchAll();
        $folder = $this->root->getUserFolder($user->getUID());
        foreach ($rows as $row) {
            $file = $folder->getFirstNodeById((int)$row['fileid']);
            if (!$file || !$file->isReadable()) continue;
            $link = $this->urls->linkToRoute('files.View.showFile',['fileid'=>$file->getId()]);
            $hits[] = new SearchResultEntry('', $file->getName(), $folder->getRelativePath($file->getPath()), $link, 'icon-filetype-text');
        }
        return count($rows) < $limit ? SearchResult::complete($this->getName(),$hits)
            : SearchResult::paginated($this->getName(),$hits,$offset + $limit);
    }
}
