<?php
namespace OCA\Scanpost\AppInfo;
use OCP\AppFramework\App;
use OCP\AppFramework\Bootstrap\{IBootContext,IBootstrap,IRegistrationContext};
use OCA\Scanpost\Search\Scans;
final class Application extends App implements IBootstrap {
    public function __construct(array $params = []) { parent::__construct('scanpost', $params); }
    public function register(IRegistrationContext $context): void { $context->registerSearchProvider(Scans::class);
 }
    public function boot(IBootContext $context): void {}
}
